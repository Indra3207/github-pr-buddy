# Contributing to GitHub PR Buddy

Thank you for your interest in contributing! Here's how to get started.

## Development Setup

1. Fork the repository
2. Clone your fork: `git clone https://github.com/YOUR_USERNAME/github-pr-buddy.git`
3. Follow the [Getting Started](README.md#-getting-started) guide
4. Create a feature branch: `git checkout -b feature/your-feature`

## Code Standards

- Follow existing code style and naming conventions
- Write descriptive commit messages
- Add unit tests for new business logic
- Add MockMvc tests for new controller endpoints
- Ensure all existing tests pass before submitting

## Pull Request Process

1. Update documentation if you change APIs or configuration
2. Run the full test suite: `./mvnw clean test`
3. Create a Pull Request with a clear description
4. Reference any related issues

## Architecture Rules

- **Controllers**: No business logic. Only receive → validate → delegate → respond.
- **Services**: All business logic lives here.
- **DTOs**: Never expose JPA entities to API consumers.
- **Mappers**: Centralize data conversion between layers.
- **Exception Handlers**: Return consistent JSON error responses.

## Reporting Issues

Use GitHub Issues with the provided templates. Include:
- Steps to reproduce
- Expected behavior
- Actual behavior
- Environment details (OS, Java version, Spring Boot version)
