# Plain Java AI-Native Task Manager

A framework-free REST-style Task Manager built in **Java 17+** that uses an LLM (Google Gemini) to convert natural language into structured tasks and break complex tasks into subtasks. It mimics a REST API by returning standardized 'ApiResponse' wrappers ('200', '201', '400', '404', '422', '502', '503') so the service layer can later sit behind Spring Boot controllers without code changes.

---

## Features & Design Patterns

* **Immutable Domain Models ('Builder' Pattern):** 'Task' and 'TaskQuery' are immutable and constructed via separate 'TaskBuilder' and 'TaskQueryBuilder' classes.
* **REST-Style API Facade ('TaskApi'):** Exposes HTTP-like operations returning 'ApiResponse' with status codes and a single consistent nested JSON error shape.
* **Custom Exception Hierarchy ('Inheritance' & 'Factory'):** 'ApiException' subclasses ('ValidationException', 'NotFoundException', 'ConflictException', 'BadGatewayException', 'ServiceUnavailableException') mapped centrally via 'ErrorResponseFactory'.
* **Thread-Safe Storage & Idempotency ('Singleton' Pattern):** 'InMemoryTaskRepository' (with cascade subtask deletion) and 'IdempotencyStore' prevent duplicate task creation on retries ('422' on payload mismatch).
* **AI Parsing & Subtask Breakdown ('Strategy' & 'Factory' Patterns):** Supports live LLM calls ('LlmTaskParser', 'LlmBreakdownStrategy') and offline rule-based fallbacks ('RuleBasedTaskParser', 'RuleBasedBreakdownStrategy').
* **Filtering, Search, Sorting & Pagination ('Open/Closed' Principle):** Extensible 'TaskFilter' and 'SortStrategy' implementations combined inside 'TaskQuery'.
* **Lifecycle Events ('Observer' Pattern):** 'TaskService' notifies registered 'TaskEventListener' observers ('ConsoleLogListener', 'AuditTrailListener') on 'CREATED', 'UPDATED', 'COMPLETED', and 'DELETED' events.

---

## Project Structure

''''text
src/com/taskmanager/
├── Main.java                 # Live demo runner (supports Gemini API or offline fallback)
├── TestRunner.java           # Offline automated test suite using FakeLlmClient & FaultyLlmClient
├── api/                      # ApiResponse, ErrorResponseFactory, ErrorBody, ErrorDetail
├── model/                    # Task, TaskBuilder, TaskRequest, ParsedTask, Priority, PagedResult
├── exception/                # ApiException hierarchy & FieldIssue
├── repository/               # TaskRepository interface & Singleton InMemoryTaskRepository
├── store/                    # Singleton IdempotencyStore & IdempotencyRecord
├── ai/                       # TaskParser, BreakdownStrategy, ParserFactory, LlmClient, SimpleJson, Fakes
├── query/                    # TaskQuery, TaskQueryBuilder, TaskFilter & SortStrategy implementations
├── observer/                 # TaskEventListener, ConsoleLogListener, AuditTrailListener
└── service/                  # TaskService (business logic) & TaskApi (transport facade)
'''

---

## Prerequisites & Setup

* **JDK 17 or newer** (no external libraries or build tools required).
* *(Optional)* A Gemini API key from Google AI Studio for live AI parsing.

### Configuring 'LLM_API_KEY' (Never Commit Keys)
The application checks for 'LLM_API_KEY' in the following order:
1. **OS / IDE Environment Variable:** 'LLM_API_KEY'
2. **Local Properties File:** Create 'config.properties' in the project root (ignored via '.gitignore'):
   '''properties
   LLM_API_KEY=your-gemini-api-key-here
   '''
If no key is found, 'Main' automatically falls back to offline rule-based strategies.

---

## How to Compile & Run

From the project root directory:

'''bash
# 1. Compile all Java files into out/
javac -d out \$(find src -name "*.java")

# 2. Run the offline automated test suite (no API key or internet required)
java -cp out com.taskmanager.TestRunner

# 3. Run the main demo application
java -cp out com.taskmanager.Main
'''

*(On Windows PowerShell, use 'Get-ChildItem -Recurse -Filter *.java src | ForEach-Object { $_.FullName }' to gather source files for 'javac', or run 'TestRunner' and 'Main' directly in IntelliJ IDEA / Cursor.)*

---

## HTTP-Style Status Codes & Error Shape

| Status Code | Meaning | Trigger Condition |
| :--- | :--- | :--- |
| **'200 OK'** | Success | 'getTask', 'listTasks', 'updateTask', 'deleteTask', 'listSubtasks' |
| **'201 Created'** | Resource Created | 'createTask', 'createTaskFromText', 'createSubtask', 'breakDownTask' |
| **'400 Bad Request'** | Validation Error | Empty title/description, invalid boolean/priority, impossible calendar date (e.g. '2026-02-30'), or adding a subtask to a subtask |
| **'404 Not Found'** | Missing Resource | Task ID or parent task ID does not exist |
| **'422 Unprocessable Entity'** | Idempotency Conflict | Reusing an 'idempotencyKey' with a different request payload |
| **'502 Bad Gateway'** | Upstream Model Failure | LLM timeout/error, malformed JSON, or model output failing domain validation ("never trust the model") |
| **'503 Service Unavailable'** | Missing Configuration | LLM strategy invoked without 'LLM_API_KEY' configured |

### Consistent JSON Error Format
All error responses ('400'–'503') return the exact same nested structure:
'''json
{
  "error": {
    "code": "VALIDATION_ERROR",
    "message": "Validation failed",
    "details": [
      { "field": "title", "issue": "must not be empty" }
    ]
  }
}
'''

---

## Extending with a Custom 'TaskParser'

Natural-language parsing is decoupled behind the 'TaskParser' interface ('com.taskmanager.ai.TaskParser'):

'''java
package com.taskmanager.ai;

import com.taskmanager.model.ParsedTask;

public interface TaskParser {
    ParsedTask parse(String text, String today);
}
'''

To plug in a new parser (such as an Gemin LLM client or a custom regex parser):
1. Create a class implementing 'TaskParser' and return a 'ParsedTask(title, description, dueDate, recurrence)'.
2. Pass your implementation into 'TaskService' via constructor injection:
   '''java
   TaskParser customParser = new MyCustomTaskParser();
   TaskService service = new TaskService(
       InMemoryTaskRepository.getInstance(),
       IdempotencyStore.getInstance(),
       customParser,
       new RuleBasedBreakdownStrategy()
   );
   '''
'TaskService' automatically validates the resulting 'ParsedTask' before saving, enforcing the *"never trust the model"* rule for any parser implementation.
