package com.qyy.travellingassistantagent.client;

import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class BochaClientTest {
    @Resource
    BochaClient bochaClient;

    @Test
    void search() {
        String result = bochaClient.search("成都");
        System.out.println(result);
    }
}