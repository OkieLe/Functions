CREATE TABLE IF NOT EXISTS diagnostic_records (
  recordId TEXT NOT NULL PRIMARY KEY,
  packageName TEXT NOT NULL,
  functionId TEXT NOT NULL,
  scope TEXT NOT NULL,
  outcomeCategory TEXT NOT NULL,
  outcomeCode TEXT NOT NULL,
  terminalCompletedAtEpochMillis INTEGER NOT NULL,
  captureProvenance TEXT NOT NULL,
  requestPayloadJson TEXT,
  resultPayloadJson TEXT,
  historySequence INTEGER NOT NULL,
  providerOrExceptionDetailAvailable INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS index_diagnostic_records_terminalCompletedAtEpochMillis_recordId
  ON diagnostic_records(terminalCompletedAtEpochMillis, recordId);
CREATE INDEX IF NOT EXISTS index_diagnostic_records_historySequence
  ON diagnostic_records(historySequence);
