package legaltech;

public final class Main {
    public static void main(String[] args) throws Exception {
        LayeredConfig config = LayeredConfig.fromEnvironment();
        TenantKeyWorkflow workflow = new TenantKeyWorkflow(new InfraiClient(config));
        TenantKeyWorkflow.TenantRecord tenant = workflow.provision(config.tenantName(), config.userEmail());
        try {
            System.out.println("tenant user=" + tenant.userId() + ", key id=" + tenant.keyId());
            System.out.println("plaintext key returned once; store it now: " + tenant.plaintextKey());
            System.out.println("matter intake=MATTER-" + config.tenantName() + "-001");
            System.out.println("signed document delivery=RECORDED");
            System.out.println("deadline follow-up=" + workflow.planFollowUp(3, true));
            System.out.println("practice key revoked=" + workflow.practiceKeyTransition(config.tenantName()));
        } finally {
            workflow.cleanupTenant(tenant);
            System.out.println("tenant user deleted and key revoked");
        }
    }
}
