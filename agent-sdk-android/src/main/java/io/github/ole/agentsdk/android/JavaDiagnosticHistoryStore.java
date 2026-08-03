package io.github.ole.agentsdk.android;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import io.github.ole.agentsdk.api.CaptureProvenance;
import io.github.ole.agentsdk.api.DiagnosticHistoryQuery;
import io.github.ole.agentsdk.api.DiagnosticHistoryResult;
import io.github.ole.agentsdk.api.DiagnosticHistoryViewport;
import io.github.ole.agentsdk.api.DiagnosticOutcomeCategory;
import io.github.ole.agentsdk.api.DiagnosticRecord;
import io.github.ole.agentsdk.api.FunctionScope;
import io.github.ole.agentsdk.api.InvocationCode;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/** JVM-package-private, fail-open diagnostics persistence. */
final class JavaDiagnosticHistoryStore {
  static final String DEFAULT_DATABASE_NAME = "agent-sdk-diagnostic-history.db";
  private final Database database;
  private final CursorCodec cursorCodec;

  private JavaDiagnosticHistoryStore(Database database, CursorCodec cursorCodec) { this.database = database; this.cursorCodec = cursorCodec; }
  static JavaDiagnosticHistoryStore open(Context context) { return open(context, DEFAULT_DATABASE_NAME); }
  static JavaDiagnosticHistoryStore open(Context context, String name) {
    try { return new JavaDiagnosticHistoryStore(new Database(context.getApplicationContext(), name), CursorCodec.open(context)); }
    catch (Throwable ignored) { return new JavaDiagnosticHistoryStore(null, null); }
  }
  void enqueue(DiagnosticRecord record) { try { if (database != null) database.insert(redacted(record)); } catch (Throwable ignored) {} }
  DiagnosticHistoryViewport history(int limit) {
    int normalized = io.github.ole.agentsdk.api.DiagnosticModelsKt.normalizeDiagnosticHistoryLimit(limit);
    DiagnosticHistoryResult result = history(new DiagnosticHistoryQuery(null, null, null, null, null, normalized, null));
    if (result instanceof DiagnosticHistoryResult.Page) {
      DiagnosticHistoryResult.Page page = (DiagnosticHistoryResult.Page) result;
      return new DiagnosticHistoryViewport(page.getRecords(), page.getQuery().getLimit());
    }
    return DiagnosticHistoryViewport.Companion.empty(normalized);
  }
  DiagnosticHistoryResult history(DiagnosticHistoryQuery requested) {
    DiagnosticHistoryQuery query = requested.normalized();
    try {
      CursorToken cursor = null;
      if (query.getCursor() != null) {
        if (cursorCodec == null || (cursor = cursorCodec.decode(query.getCursor(), query)) == null) return DiagnosticHistoryResult.InvalidCursor.INSTANCE;
      }
      long snapshot = cursor == null ? (database == null ? 0L : database.maxHistorySequence()) : cursor.snapshot;
      ArrayList<DiagnosticRecord> records = database == null ? new ArrayList<>() : database.newestFirst(query, snapshot, cursor, query.getLimit() + 1);
      ArrayList<DiagnosticRecord> page = new ArrayList<>(records.subList(0, Math.min(query.getLimit(), records.size())));
      String next = null;
      if (records.size() > query.getLimit() && cursorCodec != null && !page.isEmpty()) {
        DiagnosticRecord last = page.get(page.size() - 1);
        next = cursorCodec.encode(query, snapshot, last.getTerminalCompletedAtEpochMillis(), last.getRecordId());
      }
      return new DiagnosticHistoryResult.Page(page, query, next);
    } catch (Throwable ignored) { return new DiagnosticHistoryResult.Page(new ArrayList<>(), query, null); }
  }
  void close() { try { if (database != null) database.close(); } catch (Throwable ignored) {} }
  private static DiagnosticRecord redacted(DiagnosticRecord r) {
    if (r.getCaptureProvenance() == CaptureProvenance.Captured && r.getRequestPayloadJson() != null && r.getResultPayloadJson() != null) return r;
    CaptureProvenance provenance = r.getCaptureProvenance() == CaptureProvenance.Disabled ? CaptureProvenance.Disabled : CaptureProvenance.SafelySkipped;
    return new DiagnosticRecord(r.getRecordId(), r.getPackageName(), r.getFunctionId(), r.getScope(), r.getOutcomeCategory(), r.getOutcomeCode(), r.getTerminalCompletedAtEpochMillis(), provenance, null, null, r.getProviderOrExceptionDetailAvailable());
  }

  private static final class CursorToken { final long snapshot, timestamp; final String recordId; CursorToken(long s,long t,String r){snapshot=s;timestamp=t;recordId=r;} }
  private static final class CursorCodec {
    private static final Base64.Encoder ENCODER=Base64.getUrlEncoder().withoutPadding(); private static final Base64.Decoder DECODER=Base64.getUrlDecoder();
    private final byte[] key; private CursorCodec(byte[] key){this.key=key;}
    static CursorCodec open(Context context) {
      synchronized (CursorCodec.class) {
        android.content.SharedPreferences p=context.getApplicationContext().getSharedPreferences("agent_sdk_diagnostic_cursor", Context.MODE_PRIVATE);
        String existing=p.getString("hmac_signing_key_v1", null); if(existing!=null)return new CursorCodec(DECODER.decode(existing));
        byte[] generated=new byte[32];new SecureRandom().nextBytes(generated);if(!p.edit().putString("hmac_signing_key_v1",ENCODER.encodeToString(generated)).commit())throw new IllegalStateException("Cannot save key");return new CursorCodec(generated);
      }
    }
    String encode(DiagnosticHistoryQuery q,long snapshot,long timestamp,String id) {
      try { ByteArrayOutputStream bytes=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(bytes);out.writeInt(1);out.writeInt(1);out.write(fingerprint(q));out.writeLong(snapshot);out.writeLong(timestamp);out.writeUTF(id);out.close();byte[] payload=bytes.toByteArray();return ENCODER.encodeToString(payload)+"."+ENCODER.encodeToString(mac(payload)); } catch(Exception e){throw new IllegalStateException(e);}
    }
    CursorToken decode(String token, DiagnosticHistoryQuery q) {
      try {String[] parts=token.split("\\.",-1);if(parts.length!=2)return null;byte[] payload=DECODER.decode(parts[0]);if(!MessageDigest.isEqual(mac(payload),DECODER.decode(parts[1])))return null;DataInputStream in=new DataInputStream(new ByteArrayInputStream(payload));if(in.readInt()!=1||in.readInt()!=1)return null;byte[] fp=new byte[32];in.readFully(fp);if(!MessageDigest.isEqual(fp,fingerprint(q)))return null;CursorToken result=new CursorToken(in.readLong(),in.readLong(),in.readUTF());return result.snapshot<0||in.available()!=0?null:result;}catch(Throwable ignored){return null;}
    }
    private byte[] mac(byte[] payload)throws Exception{Mac mac=Mac.getInstance("HmacSHA256");mac.init(new SecretKeySpec(key,"HmacSHA256"));return mac.doFinal(payload);}
    private static byte[] fingerprint(DiagnosticHistoryQuery q)throws Exception {ByteArrayOutputStream bytes=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(bytes);nullable(out,q.getPackageName());nullable(out,q.getFunctionId());nullable(out,q.getOutcomeCategory()==null?null:q.getOutcomeCategory().name());nullableLong(out,q.getStartCompletedAtEpochMillis());nullableLong(out,q.getEndCompletedAtEpochMillis());out.writeInt(q.getLimit());out.close();return MessageDigest.getInstance("SHA-256").digest(bytes.toByteArray());}
    private static void nullable(DataOutputStream out,String value)throws Exception{out.writeBoolean(value!=null);if(value!=null)out.writeUTF(value);} private static void nullableLong(DataOutputStream out,Long value)throws Exception{out.writeBoolean(value!=null);if(value!=null)out.writeLong(value);}
  }
  private static final class Database extends SQLiteOpenHelper {
    Database(Context c,String n){super(c,n,null,2);} public void onCreate(SQLiteDatabase db){db.execSQL("CREATE TABLE diagnostic_records (recordId TEXT NOT NULL PRIMARY KEY, packageName TEXT NOT NULL, functionId TEXT NOT NULL, scope TEXT NOT NULL, outcomeCategory TEXT NOT NULL, outcomeCode TEXT NOT NULL, terminalCompletedAtEpochMillis INTEGER NOT NULL, captureProvenance TEXT NOT NULL, requestPayloadJson TEXT, resultPayloadJson TEXT, historySequence INTEGER NOT NULL, providerOrExceptionDetailAvailable INTEGER NOT NULL)");db.execSQL("CREATE INDEX index_diagnostic_records_terminal ON diagnostic_records(terminalCompletedAtEpochMillis, recordId)");db.execSQL("CREATE INDEX index_diagnostic_records_historySequence ON diagnostic_records(historySequence)");}
    public void onUpgrade(SQLiteDatabase db,int oldVersion,int newVersion){if(oldVersion<2){db.execSQL("ALTER TABLE diagnostic_records ADD COLUMN requestPayloadJson TEXT");db.execSQL("ALTER TABLE diagnostic_records ADD COLUMN resultPayloadJson TEXT");db.execSQL("ALTER TABLE diagnostic_records ADD COLUMN historySequence INTEGER NOT NULL DEFAULT 0");db.execSQL("UPDATE diagnostic_records AS current SET historySequence = (SELECT COUNT(*) FROM diagnostic_records AS prior WHERE prior.recordId <= current.recordId)");db.execSQL("CREATE INDEX IF NOT EXISTS index_diagnostic_records_historySequence ON diagnostic_records(historySequence)");}}
    synchronized void insert(DiagnosticRecord r){SQLiteDatabase db=getWritableDatabase();db.beginTransaction();try{ContentValues v=new ContentValues();v.put("recordId",r.getRecordId());v.put("packageName",r.getPackageName());v.put("functionId",r.getFunctionId());v.put("scope",r.getScope().name());v.put("outcomeCategory",r.getOutcomeCategory().name());v.put("outcomeCode",r.getOutcomeCode().name());v.put("terminalCompletedAtEpochMillis",r.getTerminalCompletedAtEpochMillis());v.put("captureProvenance",r.getCaptureProvenance().name());v.put("requestPayloadJson",r.getRequestPayloadJson());v.put("resultPayloadJson",r.getResultPayloadJson());v.put("historySequence",maxHistorySequence()+1);v.put("providerOrExceptionDetailAvailable",r.getProviderOrExceptionDetailAvailable()?1:0);db.insertOrThrow("diagnostic_records",null,v);db.setTransactionSuccessful();}finally{db.endTransaction();}}
    synchronized long maxHistorySequence(){Cursor c=getReadableDatabase().rawQuery("SELECT COALESCE(MAX(historySequence), 0) FROM diagnostic_records",null);try{return c.moveToFirst()?c.getLong(0):0L;}finally{c.close();}}
    synchronized ArrayList<DiagnosticRecord> newestFirst(DiagnosticHistoryQuery q,long snapshot,CursorToken cursor,int limit){ArrayList<String>w=new ArrayList<>(),a=new ArrayList<>();w.add("historySequence <= ?");a.add(Long.toString(snapshot));add(w,a,q.getPackageName(),"packageName = ?");add(w,a,q.getFunctionId(),"functionId = ?");if(q.getOutcomeCategory()!=null)add(w,a,q.getOutcomeCategory().name(),"outcomeCategory = ?");if(q.getStartCompletedAtEpochMillis()!=null){w.add("terminalCompletedAtEpochMillis >= ?");a.add(q.getStartCompletedAtEpochMillis().toString());}if(q.getEndCompletedAtEpochMillis()!=null){w.add("terminalCompletedAtEpochMillis <= ?");a.add(q.getEndCompletedAtEpochMillis().toString());}if(cursor!=null){w.add("(terminalCompletedAtEpochMillis < ? OR (terminalCompletedAtEpochMillis = ? AND recordId < ?))");a.add(Long.toString(cursor.timestamp));a.add(Long.toString(cursor.timestamp));a.add(cursor.recordId);}Cursor rows=getReadableDatabase().query("diagnostic_records",null,String.join(" AND ",w),a.toArray(new String[0]),null,null,"terminalCompletedAtEpochMillis DESC, recordId DESC",Integer.toString(limit));try{ArrayList<DiagnosticRecord> result=new ArrayList<>();while(rows.moveToNext())result.add(row(rows));return result;}finally{rows.close();}}
    private static void add(ArrayList<String>w,ArrayList<String>a,String v,String clause){if(v!=null){w.add(clause);a.add(v);}}
    private static DiagnosticRecord row(Cursor c){return new DiagnosticRecord(c.getString(c.getColumnIndexOrThrow("recordId")),c.getString(c.getColumnIndexOrThrow("packageName")),c.getString(c.getColumnIndexOrThrow("functionId")),FunctionScope.valueOf(c.getString(c.getColumnIndexOrThrow("scope"))),DiagnosticOutcomeCategory.valueOf(c.getString(c.getColumnIndexOrThrow("outcomeCategory"))),InvocationCode.valueOf(c.getString(c.getColumnIndexOrThrow("outcomeCode"))),c.getLong(c.getColumnIndexOrThrow("terminalCompletedAtEpochMillis")),CaptureProvenance.valueOf(c.getString(c.getColumnIndexOrThrow("captureProvenance"))),c.getString(c.getColumnIndexOrThrow("requestPayloadJson")),c.getString(c.getColumnIndexOrThrow("resultPayloadJson")),c.getInt(c.getColumnIndexOrThrow("providerOrExceptionDetailAvailable"))!=0);}
  }
}
