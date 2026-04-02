Registration & Notification System
A distributed system for user registration and automated welcome email delivery, built on a microservices architecture with robust message delivery guarantees.

🏗 Project Architecture
The system consists of two main services:

Reg-Service (Port 8080): Manages user registration, persists data in PostgreSQL, and initiates events using the Transactional Outbox Pattern.

Email-Srv (Port 8889): Consumes events from RabbitMQ, ensures processing idempotency via an H2 database, and sends formatted HTML emails using Thymeleaf.

✨ Key Features
Transactional Outbox Pattern: Ensures that a user registration event is published to the broker only after the user has been successfully saved to the primary database.

Retry Policy & DLQ: Features a robust retry mechanism (3 attempts with exponential backoff) and automatic routing to a Dead Letter Queue upon terminal failure.

Idempotent Consumer: Protects against duplicate emails during "at-least-once" message delivery by verifying the eventId in a local H2 database.

Distributed Tracing: Implements Correlation IDs in logs to track the complete request lifecycle across service boundaries.

Tech Stack
Java 21 / Spring Boot 3+

RabbitMQ: Message Broker

PostgreSQL: Primary database for reg-service

H2 Database: Local storage for idempotency in email-srv

Liquibase: Database migrations

Thymeleaf: HTML email templating

Testcontainers: Integration testing within Docker containers

🚀 Quick Start
To spin up the entire infrastructure and services, run:

Bash
docker-compose up --build
Access Points: 

User Registration API: POST http://localhost:8080/api/v1/users

RabbitMQ Management UI: http://localhost:15672 (guest/guest)

H2 Console (Email-Srv): http://localhost:8889/h2-console

🧪 Testing
The project includes comprehensive Unit and Integration tests:

EmailSenderServiceImplTest: Verifies email template processing and delivery logic.

UserNotificationListenerIntegrationTest: Covers the full RabbitMQ consumption lifecycle and validates the Retry Policy.