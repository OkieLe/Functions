package io.github.ole.todo.appfunctions

import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import androidx.appfunctions.AppFunctionService
import androidx.appfunctions.metadata.AppFunctionObjectTypeMetadata
import androidx.appfunctions.metadata.AppFunctionReferenceTypeMetadata
import androidx.test.core.app.ApplicationProvider
import io.github.ole.todo.TodoApplication
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = TodoApplication::class)
class TodoContractMetadataTest {
    private val application: TodoApplication = ApplicationProvider.getApplicationContext()
    private val inventory = `$BaseTodoAppFunctionService_AppFunctionInventory`()

    @Test
    fun `generated inventory exactly matches the six function catalog`() {
        val contracts = TodoFunctionContract.functions

        assertEquals(EXPECTED_FUNCTIONS, contracts.map(FunctionContract::name))
        assertEquals(
            contracts.map { PREFIX + it.name },
            inventory.functionIdToMetadataMap.keys.toList(),
        )
        assertEquals(6, contracts.map(FunctionContract::name).distinct().size)

        contracts.forEach { contract ->
            assertTrue("${contract.name} purpose is blank", contract.purpose.isNotBlank())
            assertTrue("${contract.name} signature is blank", contract.signature.isNotBlank())
            assertTrue("${contract.name} result description is blank", contract.resultDescription.isNotBlank())
            assertTrue("${contract.name} has no result fields", contract.resultFields.isNotEmpty())
            assertTrue("${contract.name} has no valid example input", contract.example.input.isNotEmpty())
            assertTrue(
                "${contract.name} has no abbreviated result example",
                contract.example.abbreviatedResult.isNotEmpty(),
            )

            val metadata = inventory.functionIdToMetadataMap.getValue(PREFIX + contract.name)
            assertTrue(metadata.isEnabledByDefault)
            assertEquals(contract.parameters.map { it.name }, metadata.parameters.map { it.name })
            assertTrue(metadata.parameters.all { it.isRequired })
            assertEquals(
                contract.parameters.map { it.description },
                metadata.parameters.map { it.description },
            )
            assertTrue(metadata.parameters.all { it.description.isNotBlank() })
            assertEquals(contract.resultDescription, metadata.response.description)
            assertTrue(metadata.response.description.isNotBlank())

            val response = metadata.response.valueType as AppFunctionReferenceTypeMetadata
            assertEquals(contract.resultType, response.referenceDataType.substringAfterLast('.'))
            val result = inventory.componentsMetadata.dataTypes.getValue(response.referenceDataType)
                as AppFunctionObjectTypeMetadata
            assertEquals(contract.resultFields.map { it.name }.toSet(), result.properties.keys)
            assertEquals(contract.resultFields.map { it.name }, result.required)
            assertEquals(
                contract.resultFields.associate { it.name to it.description },
                result.properties.mapValues { it.value.description },
            )
            assertTrue(result.description.isNotBlank())
            assertTrue(result.properties.values.all { it.description.isNotBlank() })

            contract.rules.forEach { rule ->
                assertTrue("${contract.name} metadata omits rule: $rule", contract.purpose.contains(rule))
            }
            contract.errors.forEach { error ->
                assertTrue(
                    "${contract.name} metadata omits ${error.category}",
                    contract.purpose.contains(error.description),
                )
            }
        }
    }

    @Test
    fun `packaged metadata publishes catalog purpose and exact field semantics`() {
        val xml = checkNotNull(
            javaClass.classLoader?.getResourceAsStream("assets/todo_app_functions.xml"),
        ).bufferedReader().use { it.readText() }

        var previousFunctionOffset = -1
        TodoFunctionContract.functions.forEach { contract ->
            val functionId = PREFIX + contract.name
            val functionOffset = xml.indexOf("<functionId>$functionId</functionId>")
            assertTrue("Packaged metadata is missing $functionId", functionOffset > previousFunctionOffset)
            previousFunctionOffset = functionOffset
            assertTrue(xml.contains("<description>${contract.purpose}</description>"))
            contract.parameters.forEach { parameter ->
                assertTrue(xml.contains("<name>${parameter.name}</name>"))
                assertTrue(xml.contains("<description>${parameter.description}</description>"))
            }
            assertTrue(xml.contains("<description>${contract.resultDescription}</description>"))
        }

        assertTrue(xml.contains(TodoFunctionContract.OPAQUE_STABLE_ID_RULE))
        assertTrue(xml.contains(TodoFunctionContract.ISO_CALENDAR_DATE_RULE))
        assertTrue(xml.contains(TodoFunctionContract.EXCLUSIVE_PENDING_DEADLINE_RULE))
        assertTrue(xml.contains(TodoFunctionContract.COMPLETED_INCLUSIVE_LITERAL_SEARCH_RULE))
        assertTrue(xml.contains(TodoFunctionContract.TODO_RESULT_TYPE_DESCRIPTION))
        assertTrue(xml.contains(TodoFunctionContract.QUERY_RESULT_TYPE_DESCRIPTION))
        TodoFunctionContract.todoResultFields.forEach { field ->
            assertTrue(xml.contains("<description>${field.description}</description>"))
        }
        TodoFunctionContract.queryResultFields.forEach { field ->
            assertTrue(xml.contains("<description>${field.description}</description>"))
        }
    }

    @Test
    fun `typed errors appear only on applicable function contracts`() {
        val errorsByFunction = TodoFunctionContract.functions.associate { contract ->
            contract.name to contract.errors.map { it.category }.toSet()
        }

        assertEquals(setOf(INVALID_ARGUMENT), errorsByFunction.getValue("createTodo"))
        assertEquals(setOf(ELEMENT_NOT_FOUND), errorsByFunction.getValue("completeTodo"))
        assertEquals(setOf(ELEMENT_NOT_FOUND), errorsByFunction.getValue("deleteTodo"))
        assertEquals(
            setOf(ELEMENT_NOT_FOUND, INVALID_ARGUMENT),
            errorsByFunction.getValue("changeTodoDueDate"),
        )
        assertEquals(setOf(INVALID_ARGUMENT), errorsByFunction.getValue("listTodosBefore"))
        assertEquals(setOf(INVALID_ARGUMENT), errorsByFunction.getValue("searchTodos"))
    }

    @Suppress("DEPRECATION")
    @Test
    fun `generated provider is the sole global manifest protected service`() {
        val component = ComponentName(application, TodoAppFunctionService::class.java)
        val serviceInfo = application.packageManager.getServiceInfo(component, 0)
        assertTrue(serviceInfo.exported)
        assertEquals(BIND_PERMISSION, serviceInfo.permission)
        assertTrue(AppFunctionService::class.java.isAssignableFrom(TodoAppFunctionService::class.java))

        val providers = application.packageManager.queryIntentServices(
            Intent(APP_FUNCTION_ACTION).setPackage(application.packageName),
            PackageManager.MATCH_ALL,
        )
        assertEquals(1, providers.size)
        assertEquals(component.className, providers.single().serviceInfo.name)
        assertEquals(BIND_PERMISSION, providers.single().serviceInfo.permission)
        assertNotNull(providers.single().filter)
        assertFalse(providers.single().serviceInfo.name.contains("Activity"))
    }

    private companion object {
        const val PREFIX = "io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#"
        const val INVALID_ARGUMENT = "INVALID_ARGUMENT"
        const val ELEMENT_NOT_FOUND = "ELEMENT_NOT_FOUND"
        const val BIND_PERMISSION = "android.permission.BIND_APP_FUNCTION_SERVICE"
        const val APP_FUNCTION_ACTION = "android.app.appfunctions.AppFunctionService"

        val EXPECTED_FUNCTIONS = listOf(
            "createTodo",
            "completeTodo",
            "deleteTodo",
            "changeTodoDueDate",
            "listTodosBefore",
            "searchTodos",
        )
    }
}
