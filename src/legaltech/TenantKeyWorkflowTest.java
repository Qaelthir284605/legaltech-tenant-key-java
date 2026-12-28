package legaltech;

public final class TenantKeyWorkflowTest {
    public static void main(String[] args) {
        TenantKeyWorkflow workflow = new TenantKeyWorkflow(null);
        String result = workflow.planFollowUp(3, true);
        if (!"FOLLOW_UP_REQUIRED".equals(result)) {
            throw new AssertionError("expected FOLLOW_UP_REQUIRED, got " + result);
        }
        System.out.println("PASS: delivered document due in 3 days requires follow-up");
    }
}
