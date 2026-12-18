package com.github.app.rest;

import static org.junit.Assert.assertSame;
import static org.mockito.Mockito.verify;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnitRunner;

import com.github.app.api.MessageApi;
import com.github.domain.model.Message;
import com.github.domain.service.MessageService;
import com.github.domain.util.MessageMatcher;

@RunWith(MockitoJUnitRunner.class)
public class MessageControllerUnitTest {
    @Mock
    private MessageService messageService;
    @InjectMocks
    private MessageController messageController;

    @Test
    public void sendsMessageWithGeneratedIdAndDate() {
        MessageApi input = new MessageApi();
        input.setFrom("sender");
        input.setTo("recipient");
        input.setText("Hello");
        Message expected = new Message();
        expected.setFrom("sender");
        expected.setTo("recipient");
        expected.setText("Hello");
        Message response = new Message();
        MessageMatcher matcher = new MessageMatcher(expected);
        Mockito.when(messageService.deliverMessage(ArgumentMatchers.argThat(matcher))).thenReturn(response);

        assertSame(response, messageController.createMessage(input));
        verify(messageService).deliverMessage(ArgumentMatchers.argThat(matcher));
    }
}
