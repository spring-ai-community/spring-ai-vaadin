package org.spring.framework.ai.vaadin;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(
    properties = {"spring.ai.openai.api-key=test", "spring.ai.mcp.client.enabled=false"})
class SpringAiVaadinApplicationTests {

  @Test
  void contextLoads() {}
}
