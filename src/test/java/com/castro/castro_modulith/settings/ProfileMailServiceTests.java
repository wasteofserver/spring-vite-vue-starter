package com.castro.castro_modulith.settings;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ProfileMailServiceTests {
    @Test
    void sendsToTheRequestedAddressWithConfiguredSender() {
        JavaMailSender sender = mock(JavaMailSender.class);
        ObjectProvider<JavaMailSender> provider = mockProvider(sender);
        new ProfileMailService(provider, "sender@example.com").sendTestEmail("user@example.com");
        var message = org.mockito.ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(sender).send(message.capture());
        assertArrayEquals(new String[] {"user@example.com"}, message.getValue().getTo());
        assertEquals("sender@example.com", message.getValue().getFrom());
    }

    @Test
    void reportsMissingConfigurationAndDeliveryErrors() {
        assertThrows(IllegalStateException.class,
                () -> new ProfileMailService(mockProvider(null), "").sendTestEmail("user@example.com"));
        JavaMailSender sender = mock(JavaMailSender.class);
        doThrow(new MailSendException("failure")).when(sender).send(any(SimpleMailMessage.class));
        assertThrows(IllegalStateException.class,
                () -> new ProfileMailService(mockProvider(sender), "").sendTestEmail("user@example.com"));
    }

    @SuppressWarnings("unchecked")
    private ObjectProvider<JavaMailSender> mockProvider(JavaMailSender sender) {
        ObjectProvider<JavaMailSender> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(sender);
        return provider;
    }
}