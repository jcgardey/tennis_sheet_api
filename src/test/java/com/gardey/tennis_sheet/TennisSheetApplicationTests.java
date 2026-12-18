package com.gardey.tennis_sheet;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

// Own JWT key so the test doesn't depend on JWT_SECRET being in the local .env
@SpringBootTest(properties = "app.jwt.secret=dGVzdC1zZWNyZXQta2V5LWZvci10ZW5uaXMtc2hlZXQtand0")
class TennisSheetApplicationTests {

	@Test
	void contextLoads() {
	}

}
