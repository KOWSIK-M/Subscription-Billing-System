-- Seed email templates for the Notification Service
-- Place this in notification-service/src/main/resources/data.sql

-- Password Reset OTP Email (used for all password reset flows and initial request)
INSERT IGNORE INTO templates (name, subject, body, created_at)
VALUES (
    'PASSWORD_RESET_OTP',
    'Your Password Reset Code',
    'Hi {{firstName}},

We received a request to reset your password for your account ({{username}}).

Your one-time password (OTP) is: {{otp}}

This code will expire in {{expiryMinutes}} minutes.

Do not share this code with anyone. If you did not request this, please ignore this email.

Thanks,
Subscription Billing System Team',
    NOW()
);

-- Password Reset Success (sent after password is successfully reset)
INSERT IGNORE INTO templates (name, subject, body, created_at)
VALUES (
    'PASSWORD_RESET_SUCCESS',
    'Your Password Has Been Successfully Reset',
    'Hi {{firstName}},

Your password for account ({{username}}) has been successfully reset.

If you did not make this change or did not request a password reset, please contact our support team immediately.

Thanks,
Subscription Billing System Team',
    NOW()
);

-- Welcome Email (sent after registration)
INSERT IGNORE INTO templates (name, subject, body, created_at)
VALUES (
    'WELCOME',
    'Welcome to Subscription Billing System!',
    'Hi {{firstName}},

Welcome to the Subscription Billing System! Your account ({{username}}) has been created successfully.

You can now browse our plans and subscribe to the one that fits your needs.

Thanks,
Subscription Billing System Team',
    NOW()
);

-- Invoice Created
INSERT IGNORE INTO templates (name, subject, body, created_at)
VALUES (
    'INVOICE_CREATED',
    'New Invoice — {{invoiceNumber}}',
    'Hi {{firstName}},

A new invoice has been generated for your subscription.

Invoice Number: {{invoiceNumber}}
Amount: {{currency}} {{amount}}
Due Date: {{dueDate}}

Please ensure payment is completed before the due date.

Thanks,
Subscription Billing System Team',
    NOW()
);

-- Payment Success
INSERT IGNORE INTO templates (name, subject, body, created_at)
VALUES (
    'PAYMENT_SUCCESS',
    'Payment Received — {{invoiceNumber}}',
    'Hi {{firstName}},

We have received your payment for invoice {{invoiceNumber}}.

Amount Paid: {{currency}} {{amount}}

Thank you for your continued subscription!

Thanks,
Subscription Billing System Team',
    NOW()
);

-- Payment Failed
INSERT IGNORE INTO templates (name, subject, body, created_at)
VALUES (
    'PAYMENT_FAILED',
    'Payment Failed — Action Required',
    'Hi {{firstName}},

We were unable to process your payment for invoice {{invoiceNumber}}.

Amount: {{currency}} {{amount}}

Please update your payment method or try again.

If you need assistance, contact our support team.

Thanks,
Subscription Billing System Team',
    NOW()
);

-- Subscription Cancelled
INSERT IGNORE INTO templates (name, subject, body, created_at)
VALUES (
    'SUBSCRIPTION_CANCELLED',
    'Your Subscription Has Been Cancelled',
    'Hi {{firstName}},

Your subscription ({{planName}}) has been cancelled as requested.

If this was a mistake, you can resubscribe anytime from your dashboard.

We hope to see you back soon!

Thanks,
Subscription Billing System Team',
    NOW()
);

-- Login Alert
INSERT IGNORE INTO templates (name, subject, body, created_at)
VALUES (
    'LOGIN_ALERT',
    'New sign-in to your SBS Broadband account',
    'Hi {{firstName}},

A new sign-in was detected for your SBS Broadband account.

Username: {{username}}
Time: {{loginTime}}

If this was not you, please change your password immediately from your dashboard.

— SBS Broadband Team',
    NOW()
);

-- Support Ticket Created
INSERT IGNORE INTO templates (name, subject, body, created_at)
VALUES (
    'TICKET_CREATED',
    'Support ticket {{ticketNumber}} created',
    'Hi {{username}},

Your support request has been received and our team will be in touch shortly.

Ticket: {{ticketNumber}}
Category: {{category}}
Subject: {{subject}}

We aim to respond within 24 hours. Track your ticket status in the dashboard.

— SBS Support Team',
    NOW()
);

-- Support Ticket Assigned
INSERT IGNORE INTO templates (name, subject, body, created_at)
VALUES (
    'TICKET_ASSIGNED',
    'Ticket {{ticketNumber}} assigned to a support agent',
    'Hi {{username}},

Good news — your support ticket has been picked up by an agent.

Ticket: {{ticketNumber}}
Subject: {{subject}}
Assigned to: {{agentName}}

Your agent is now reviewing your case.

— SBS Support Team',
    NOW()
);

-- Support Ticket Updated
INSERT IGNORE INTO templates (name, subject, body, created_at)
VALUES (
    'TICKET_UPDATED',
    'Ticket {{ticketNumber}} updated — status: {{status}}',
    'Hi {{username}},

Your support ticket has been updated by our team.

Ticket: {{ticketNumber}}
Subject: {{subject}}
New Status: {{status}}
Agent Notes: {{agentNotes}}

Log in to your dashboard to view full details.

— SBS Support Team',
    NOW()
);

-- Support Ticket Resolved
INSERT IGNORE INTO templates (name, subject, body, created_at)
VALUES (
    'TICKET_RESOLVED',
    'Ticket {{ticketNumber}} has been resolved',
    'Hi {{username}},

Great news — your support ticket has been resolved!

Ticket: {{ticketNumber}}
Subject: {{subject}}
Resolution: {{agentNotes}}

If you are not satisfied, please raise a new ticket from your dashboard.
Thank you for choosing SBS Broadband.

— SBS Support Team',
    NOW()
);

-- Support Ticket Reply (sent to subscriber when a support agent replies)
INSERT IGNORE INTO templates (name, subject, body, created_at)
VALUES (
    'TICKET_REPLY',
    'New reply on your ticket {{ticketNumber}}',
    'Hi {{username}},

Your support agent has replied to your ticket.

Ticket: {{ticketNumber}}
Subject: {{subject}}
Agent: {{agentName}}

Reply:
{{message}}

Log in to your dashboard to continue the conversation and view the full thread.

— SBS Support Team',
    NOW()
);