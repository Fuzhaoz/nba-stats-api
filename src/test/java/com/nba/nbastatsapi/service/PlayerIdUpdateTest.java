package com.nba.nbastatsapi.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Disabled;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class PlayerIdUpdateTest {

    @Autowired
    private PlayerService playerService;

    @Test
    //@Disabled("Manual database update only")
    void updateNbaPlayerIds() {

        String result = playerService.updateNbaPlayerIds();

        System.out.println(result);
    }
}