package com.pulseops.pulseops_mcp;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
		"spring.ai.openai.api-key=test-key",
		"spring.ai.google.genai.api-key=test-key",
		"spring.ai.model.chat=google-genai",
		"spring.ai.mcp.client.enabled=false"
})
class PulseopsMcpApplicationTests {

	@Test
	void contextLoads() {
	}

}