package com.org.taskmanager;

import com.org.taskmanager.ai.FakeLlmClient;
import com.org.taskmanager.ai.FaultyLlmClient;
import com.org.taskmanager.ai.LlmBreakdownStrategy;
import com.org.taskmanager.ai.LlmTaskParser;
import com.org.taskmanager.ai.RuleBasedBreakdownStrategy;
import com.org.taskmanager.ai.RuleBasedTaskParser;
import com.org.taskmanager.api.ApiResponse;
import com.org.taskmanager.model.PagedResult;
import com.org.taskmanager.model.Priority;
import com.org.taskmanager.model.Task;
import com.org.taskmanager.model.TaskRequest;
import com.org.taskmanager.observer.AuditTrailListener;
import com.org.taskmanager.query.KeywordSearchFilter;
import com.org.taskmanager.query.PriorityFilter;
import com.org.taskmanager.query.SortByDueDate;
import com.org.taskmanager.query.StatusFilter;
import com.org.taskmanager.query.TaskQuery;
import com.org.taskmanager.query.TaskQueryBuilder;
import com.org.taskmanager.repository.InMemoryTaskRepository;
import com.org.taskmanager.service.TaskApi;
import com.org.taskmanager.service.TaskService;
import com.org.taskmanager.store.IdempotencyStore;

import java.util.List;

/**
 * Offline automated test suite verifying all TaskApi endpoints, status codes,
 * idempotency rules, AI failure handling, querying, and observer behavior.
 */
public class TestRunner {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        System.out.println("=== RUNNING TASK MANAGER TEST SUITE ===\n");

        testCrudHappyPath();
        testValidationErrorsAndImpossibleDate();
        testNotFound404();
        testSubtaskLifecycleAndNestedRejection400();
        testCascadeDeleteParentRemovesSubtasks();
        testIdempotencyAndConflict422();
        testFakeLlmCalledOnceOnIdempotentRetry();
        testFaultyLlmReturns502AndSavesNothing();
        testFaultyLlmBreakdownAtomicRollback502();
        testMissingApiKeyReturns503();
        testCombinedQueryAndPaginationBeyondLastPage();
        testObserverNotificationsAndRemoval();

        System.out.println("\n==========================================");
        System.out.println("TEST SUMMARY: " + passed + " PASSED, " + failed + " FAILED");
        System.out.println("==========================================");

        if (failed > 0) {
            System.exit(1);
        }
    }

    private static TaskService freshOfflineService() {
        InMemoryTaskRepository.getInstance().clear();
        IdempotencyStore.getInstance().clear();
        return new TaskService(
                InMemoryTaskRepository.getInstance(),
                IdempotencyStore.getInstance(),
                new RuleBasedTaskParser(),
                new RuleBasedBreakdownStrategy()
        );
    }

    // 1. CRUD Happy Path (201, 200)
    private static void testCrudHappyPath() {
        TaskApi api = new TaskApi(freshOfflineService());

        ApiResponse create = api.createTask(
                new TaskRequest("Write report", "Q4 summary", "false", "2026-12-10", "HIGH"),
                null
        );
        assertEquals("Create valid task returns 201", 201, create.getStatusCode());

        ApiResponse get = api.getTask(1);
        assertEquals("Get existing task returns 200", 200, get.getStatusCode());

        ApiResponse update = api.updateTask(
                1,
                new TaskRequest("Write report", "Q4 final summary", "true", "2026-12-10", "HIGH")
        );
        assertEquals("Update existing task returns 200", 200, update.getStatusCode());

        ApiResponse delete = api.deleteTask(1);
        assertEquals("Delete existing task returns 200", 200, delete.getStatusCode());
    }

    // 2. Empty Input, Impossible Date (2026-02-30), and Retry After Fix (400 -> 201)
    private static void testValidationErrorsAndImpossibleDate() {
        TaskApi api = new TaskApi(freshOfflineService());

        ApiResponse bad = api.createTask(
                new TaskRequest("", "", "yes", "2026-02-30", "URGENT"),
                "key-validation-retry"
        );
        assertEquals("Invalid fields + impossible date returns 400", 400, bad.getStatusCode());

        // Failed requests must NOT be cached in IdempotencyStore so fixing and retrying works
        ApiResponse fixed = api.createTask(
                new TaskRequest("Valid title", "Valid description", "false", "2026-02-28", "MEDIUM"),
                "key-validation-retry"
        );
        assertEquals("Retry with fixed payload using same key returns 201", 201, fixed.getStatusCode());
    }

    // 3. Unknown IDs (404)
    private static void testNotFound404() {
        TaskApi api = new TaskApi(freshOfflineService());

        assertEquals("Get unknown ID returns 404", 404, api.getTask(999).getStatusCode());
        assertEquals("Update unknown ID returns 404", 404,
                api.updateTask(999, new TaskRequest("T", "D", "false", null, "LOW")).getStatusCode());
        assertEquals("Delete unknown ID returns 404", 404, api.deleteTask(999).getStatusCode());
        assertEquals("List subtasks for unknown parent returns 404", 404, api.listSubtasks(999).getStatusCode());
    }

    // 4. Subtasks & Subtask-of-Subtask Rejection (201, 200, 400)
    private static void testSubtaskLifecycleAndNestedRejection400() {
        TaskApi api = new TaskApi(freshOfflineService());

        api.createTask(new TaskRequest("Parent task", "Main goal", "false", null, "HIGH"), null);

        ApiResponse sub = api.createSubtask(1, new TaskRequest("Subtask 1", "Step 1", "false", null, "MEDIUM"));
        assertEquals("Create subtask under parent returns 201", 201, sub.getStatusCode());

        ApiResponse listSubs = api.listSubtasks(1);
        assertEquals("List subtasks returns 200", 200, listSubs.getStatusCode());

        ApiResponse nestedSub = api.createSubtask(2, new TaskRequest("Nested", "Not allowed", "false", null, "LOW"));
        assertEquals("Adding subtask to a subtask returns 400", 400, nestedSub.getStatusCode());

        ApiResponse nestedBreakdown = api.breakDownTask(2, null);
        assertEquals("Breaking down a subtask returns 400", 400, nestedBreakdown.getStatusCode());
    }

    // 5. Cascade Delete Parent Removes Subtasks
    private static void testCascadeDeleteParentRemovesSubtasks() {
        TaskApi api = new TaskApi(freshOfflineService());

        api.createTask(new TaskRequest("Launch App", "Build, test and deploy", "false", "2026-12-20", "HIGH"), null);
        api.breakDownTask(1, null);

        int countBefore = InMemoryTaskRepository.getInstance().findAll().size();
        assertTrue("Parent + subtasks exist before delete (" + countBefore + " items)", countBefore > 1);

        api.deleteTask(1);
        int countAfter = InMemoryTaskRepository.getInstance().findAll().size();
        assertEquals("Deleting parent cascades and removes all subtasks", 0, countAfter);
    }

    // 6. Idempotent Retry & Conflict Detection (201, 422)
    private static void testIdempotencyAndConflict422() {
        TaskApi api = new TaskApi(freshOfflineService());

        TaskRequest req1 = new TaskRequest("Pay internet", "Monthly fiber bill", "false", "2026-12-05", "MEDIUM");
        TaskRequest req2 = new TaskRequest("Pay internet", "Different description", "false", "2026-12-05", "MEDIUM");

        ApiResponse first = api.createTask(req1, "idem-key-1");
        ApiResponse repeat = api.createTask(req1, "idem-key-1");
        ApiResponse conflict = api.createTask(req2, "idem-key-1");

        assertEquals("First idempotent create returns 201", 201, first.getStatusCode());
        assertEquals("Repeated identical create returns 201", 201, repeat.getStatusCode());
        assertEquals("Only 1 task stored in repository", 1, InMemoryTaskRepository.getInstance().findAll().size());
        assertEquals("Same key with different request returns 422", 422, conflict.getStatusCode());
    }

    // 7. FakeLlmClient Invoked Only Once Across Idempotent Retries
    private static void testFakeLlmCalledOnceOnIdempotentRetry() {
        InMemoryTaskRepository.getInstance().clear();
        IdempotencyStore.getInstance().clear();
        FakeLlmClient fakeClient = new FakeLlmClient();
        String apiKey = Main.loadApiKey();
        TaskService service = new TaskService(
                InMemoryTaskRepository.getInstance(),
                IdempotencyStore.getInstance(),
                new LlmTaskParser(fakeClient, apiKey),
                new LlmBreakdownStrategy(fakeClient, apiKey)
        );
        TaskApi api = new TaskApi(service);

        ApiResponse first = api.createTaskFromText("Remind me to pay rent on the 1st", "ai-idem-1");
        ApiResponse second = api.createTaskFromText("Remind me to pay rent on the 1st", "ai-idem-1");

        assertEquals("AI task creation returns 201", 201, first.getStatusCode());
        assertEquals("AI retry returns 201", 201, second.getStatusCode());
        assertEquals("FakeLlmClient called only once across retries", 1, fakeClient.getCallCount());
        assertEquals("Only 1 AI task persisted in repository", 1, InMemoryTaskRepository.getInstance().findAll().size());
    }

    // 8. FaultyLlmClient Bad Output / Exception Returns 502 & Saves Nothing
    private static void testFaultyLlmReturns502AndSavesNothing() {
        for (FaultyLlmClient.Mode mode : FaultyLlmClient.Mode.values()) {
            InMemoryTaskRepository.getInstance().clear();
            IdempotencyStore.getInstance().clear();
            FaultyLlmClient faultyClient = new FaultyLlmClient(mode);

            TaskService service = new TaskService(
                    InMemoryTaskRepository.getInstance(),
                    IdempotencyStore.getInstance(),
                    new LlmTaskParser(faultyClient, "test-key"),
                    new LlmBreakdownStrategy(faultyClient, "test-key")
            );
            TaskApi api = new TaskApi(service);

            ApiResponse res = api.createTaskFromText("Schedule dentist appointment", null);
            assertEquals("Faulty LLM mode " + mode + " returns 502", 502, res.getStatusCode());
			assertEquals("Faulty LLM mode " + mode + " saves 0 tasks", 0, InMemoryTaskRepository.getInstance().findAll().size());
        }
    }

    	// 9. Faulty LLM Breakdown Saves Zero Subtasks on Failure (502)
    	private static void testFaultyLlmBreakdownAtomicRollback502() {
        	InMemoryTaskRepository.getInstance().clear();
        	IdempotencyStore.getInstance().clear();
        	FaultyLlmClient faultyClient = new FaultyLlmClient(FaultyLlmClient.Mode.MALFORMED_TEXT);
        	TaskService service = new TaskService(InMemoryTaskRepository.getInstance(),
        										  IdempotencyStore.getInstance(),
        										  new RuleBasedTaskParser(),
        										  new LlmBreakdownStrategy(faultyClient, "test-key"));
        	TaskApi api = new TaskApi(service);
        	api.createTask(new TaskRequest("Big Project", "Needs breakdown", "false", null, "HIGH"), null);
        	ApiResponse res = api.breakDownTask(1, null);
        	assertEquals("Malformed LLM breakdown returns 502", 502, res.getStatusCode());
        	assertEquals("No subtasks saved when breakdown fails", 0, InMemoryTaskRepository.getInstance().findByParentId(1).size());
    	}
    	
    
    // 10. Missing API Key Returns 503
    private static void testMissingApiKeyReturns503() {
    	InMemoryTaskRepository.getInstance().clear();
    	IdempotencyStore.getInstance().clear();
    	TaskService service = new TaskService(
    			InMemoryTaskRepository.getInstance(),
    			IdempotencyStore.getInstance(),
    			new LlmTaskParser(new FakeLlmClient(), null),
    			new LlmBreakdownStrategy(new FakeLlmClient(), ""));
    	TaskApi api = new TaskApi(service);
    	ApiResponse res = api.createTaskFromText("Pay rent tomorrow", null);
    	assertEquals("Missing API key returns 503", 503, res.getStatusCode());
    }
    
    
    // 11. Combined Filter + Search + Sort + Pagination Beyond Last Page
    @SuppressWarnings("unchecked")
    private static void testCombinedQueryAndPaginationBeyondLastPage() {
    	TaskApi api = new TaskApi(freshOfflineService());
    	api.createTask(new TaskRequest("Pay rent", "Apartment rent", "false", "2026-12-01", "HIGH"), null);
    	api.createTask(new TaskRequest("Pay car rent", "Rental car", "false", "2026-11-25", "HIGH"), null);
    	api.createTask(new TaskRequest("Old rent", "Already paid", "true", "2026-10-01", "HIGH"), null);
    	api.createTask(new TaskRequest("Buy milk", "Groceries", "false", "2026-11-20", "LOW"), null);
    	TaskQuery combined = new TaskQueryBuilder()
    	    	.addFilter(new StatusFilter(false))
    	    	.addFilter(new PriorityFilter(Priority.HIGH))
    	    	.addFilter(new KeywordSearchFilter("rent"))
    	    	.sortBy(new SortByDueDate(true))
    	    	.page(1)
    	    	.size(10)
    	    	.build();
    	ApiResponse page1Res = api.listTasks(combined);
    	PagedResult page1 = (PagedResult) page1Res.getBody();
    	assertEquals("Combined query returns 200", 200, page1Res.getStatusCode());
    	assertEquals("Combined query matches 2 open high-priority rent tasks", 2, page1.totalItems());
    	assertEquals("Ascending sort places earlier due date first", "Pay car rent", ((Task) page1.items().get(0)).getTitle());
    	
    	// Page beyond last page
    	TaskQuery beyondQuery = new TaskQueryBuilder().page(10).size(5).build();
    	ApiResponse beyondRes = api.listTasks(beyondQuery);
    	PagedResult beyondPage = (PagedResult) beyondRes.getBody();
    	assertEquals("Page beyond last page returns 200", 200, beyondRes.getStatusCode());
    	assertEquals("Page beyond last page returns empty items list", 0, beyondPage.items().size());
    }
    
	// 12. Observer Notifications & Removal
	private static void testObserverNotificationsAndRemoval() {
		TaskService service = freshOfflineService();
		AuditTrailListener audit = new AuditTrailListener();
		service.addListener(audit);
		TaskApi api = new TaskApi(service);
		api.createTask(new TaskRequest("Task A", "Desc A", "false", null, "MEDIUM"), null);
		api.updateTask(1, new TaskRequest("Task A", "Desc A", "true", null, "MEDIUM"));
		assertEquals("Observer recorded 1 CREATED event", 1, audit.getCount("CREATED"));
		assertEquals("Observer recorded 1 COMPLETED event", 1, audit.getCount("COMPLETED"));
		service.removeListener(audit);
		api.createTask(new TaskRequest("Task B", "Desc B", "false", null, "MEDIUM"), null);
		assertEquals("Removed observer receives 0 further events", 1, audit.getCount("CREATED"));
	}

// =========================================================================
// ASSERTION HELPERS
// =========================================================================
	private static void assertEquals(String testName, int expected, int actual) {
		if (expected == actual) {
			passed++;
			System.out.println("PASS: " + testName);
		} else {
			failed++;
			System.out.println("FAIL: " + testName + " (expected " + expected + ", got " + actual + ")");
		}
	}
	private static void assertEquals(String testName, String expected, String actual) {
		if (expected != null && expected.equals(actual)) {
			passed++;
			System.out.println("PASS: " + testName);
		} else {
			failed++;
			System.out.println("FAIL: " + testName + " (expected '" + expected + "', got '" + actual + "')");
		}
	}
	
	private static void assertTrue(String testName, boolean condition) {
		if (condition) {
				passed++;
				System.out.println("PASS: " + testName);
		} else {
			failed++;
			System.out.println("FAIL: " + testName);
		}
	}
}