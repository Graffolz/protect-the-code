package com.github;

import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;

@RunWith(SpringJUnit4ClassRunner.class)
@SpringBootTest(classes = {MocksApplication.class, NameServiceTestConfiguration.class})
@ActiveProfiles("test")
public class UserServiceUnitTest {
    @Autowired
    private UserService userService;

    @Autowired
    private NameService nameService;

    @Test
    public void returnsNameForRequestedId() {
        Mockito.when(nameService.getUserName("42")).thenReturn("Mock user name");
        Assert.assertEquals("Mock user name", userService.getUserName("42"));
        Mockito.verify(nameService).getUserName("42");
    }
}
