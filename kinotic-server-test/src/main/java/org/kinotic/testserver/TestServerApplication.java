package org.kinotic.testserver;

import org.kinotic.core.api.annotations.EnableKinotic;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * A gateway for the {@code @kinotic-ai/core} RPC tests: kinotic-core and the api gateway, with
 * {@link TestSecurityService} authenticating connections, {@link TestZoneRulesResolver} deciding where they may
 * send, {@link TestRequestAuthorizer} admitting every request and {@link ITestService} to call.
 * It needs no Elasticsearch and no authorization engine.
 */
@SpringBootApplication
@EnableKinotic
public class TestServerApplication {

	static void main(String[] args) {
		SpringApplication.run(TestServerApplication.class, args);
	}

}
