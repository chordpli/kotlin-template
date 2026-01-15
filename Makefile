# Kotlin Template Project Makefile
# ================================

.PHONY: help build clean test lint format infra-up infra-down infra-logs \
        run-service run-admin run-all stop check all

# Default target
.DEFAULT_GOAL := help

# Colors for pretty output
CYAN := \033[36m
GREEN := \033[32m
YELLOW := \033[33m
RED := \033[31m
RESET := \033[0m

# Gradle wrapper
GRADLE := ./gradlew

#==============================================================================
# Help
#==============================================================================
help: ## Show this help message
	@echo ""
	@echo "$(CYAN)Kotlin Template Project$(RESET)"
	@echo "========================"
	@echo ""
	@echo "$(GREEN)Build Commands:$(RESET)"
	@grep -E '^[a-zA-Z_-]+:.*?## .*$$' $(MAKEFILE_LIST) | grep -E '(build|clean|test|check|all)' | awk 'BEGIN {FS = ":.*?## "}; {printf "  $(CYAN)%-15s$(RESET) %s\n", $$1, $$2}'
	@echo ""
	@echo "$(GREEN)Code Quality:$(RESET)"
	@grep -E '^[a-zA-Z_-]+:.*?## .*$$' $(MAKEFILE_LIST) | grep -E '(lint|format)' | awk 'BEGIN {FS = ":.*?## "}; {printf "  $(CYAN)%-15s$(RESET) %s\n", $$1, $$2}'
	@echo ""
	@echo "$(GREEN)Infrastructure:$(RESET)"
	@grep -E '^[a-zA-Z_-]+:.*?## .*$$' $(MAKEFILE_LIST) | grep -E 'infra' | awk 'BEGIN {FS = ":.*?## "}; {printf "  $(CYAN)%-15s$(RESET) %s\n", $$1, $$2}'
	@echo ""
	@echo "$(GREEN)Application:$(RESET)"
	@grep -E '^[a-zA-Z_-]+:.*?## .*$$' $(MAKEFILE_LIST) | grep -E '(run|stop)' | awk 'BEGIN {FS = ":.*?## "}; {printf "  $(CYAN)%-15s$(RESET) %s\n", $$1, $$2}'
	@echo ""

#==============================================================================
# Build Commands
#==============================================================================
build: ## Build all modules
	@echo "$(GREEN)Building project...$(RESET)"
	$(GRADLE) build -x test

clean: ## Clean build artifacts
	@echo "$(YELLOW)Cleaning build artifacts...$(RESET)"
	$(GRADLE) clean

test: ## Run all tests
	@echo "$(GREEN)Running tests...$(RESET)"
	$(GRADLE) test

check: ## Run all checks (build + test + lint)
	@echo "$(GREEN)Running all checks...$(RESET)"
	$(GRADLE) check

all: clean build test ## Clean, build, and test

#==============================================================================
# Code Quality
#==============================================================================
lint: ## [CI] Check code style and quality (Read-only)
	@echo "$(GREEN)Checking code style and quality...$(RESET)"
	$(GRADLE) ktlintCheck detekt
	@echo "$(GREEN)Check complete. See reports at:$(RESET)"
	@echo "  build/reports/detekt/detekt.html"

format: ## [Local] Format code style and check quality
	@echo "$(GREEN)Formatting code and checking quality...$(RESET)"
	$(GRADLE) ktlintFormat detekt
	@echo "$(GREEN)Format complete. See reports at:$(RESET)"
	@echo "  build/reports/detekt/detekt.html"

detekt: ## Run static analysis with detekt
	@echo "$(GREEN)Running static analysis...$(RESET)"
	$(GRADLE) detekt
	@echo "$(GREEN)Analysis complete. Report available at:$(RESET)"
	@echo "  build/reports/detekt/detekt.html"

#==============================================================================
# Infrastructure (Docker Compose)
#==============================================================================
infra-up: ## Start infrastructure (PostgreSQL, Kafka, Redis)
	@echo "$(GREEN)Starting infrastructure...$(RESET)"
	docker compose up -d
	@echo ""
	@echo "$(GREEN)Infrastructure started:$(RESET)"
	@echo "  PostgreSQL: localhost:5432 (template/template)"
	@echo "  Kafka:      localhost:9092"
	@echo "  Redis:      localhost:6379"
	@echo "  Zookeeper:  localhost:2181"

infra-down: ## Stop infrastructure
	@echo "$(YELLOW)Stopping infrastructure...$(RESET)"
	docker compose down

infra-logs: ## Show infrastructure logs
	docker compose logs -f

infra-ps: ## Show infrastructure status
	docker compose ps

infra-reset: ## Reset infrastructure (remove volumes)
	@echo "$(RED)Resetting infrastructure (removing volumes)...$(RESET)"
	docker compose down -v

#==============================================================================
# Application
#==============================================================================
# Default profile (can be overridden: make run-service PROFILE=dev)
PROFILE ?= local

run-service: ## Run Service API (port 8080)
	@echo "$(GREEN)Starting Service API on port 8080 with profile $(PROFILE)...$(RESET)"
	$(GRADLE) :apps:service:bootRun -Pprofile=$(PROFILE)

run-admin: ## Run Admin API (port 8081)
	@echo "$(GREEN)Starting Admin API on port 8081 with profile $(PROFILE)...$(RESET)"
	$(GRADLE) :apps:admin:bootRun -Pprofile=$(PROFILE)

run-all: ## Run all applications (background)
	@echo "$(GREEN)Starting all applications with profile $(PROFILE)...$(RESET)"
	$(GRADLE) :apps:service:bootRun -Pprofile=$(PROFILE) &
	$(GRADLE) :apps:admin:bootRun -Pprofile=$(PROFILE) &
	@echo "$(GREEN)Applications starting in background$(RESET)"
	@echo "  Service API: http://localhost:8080"
	@echo "  Admin API:   http://localhost:8081"

#==============================================================================
# Development Workflow
#==============================================================================
dev: infra-up build ## Start development environment (infra + build)
	@echo ""
	@echo "$(GREEN)Development environment ready!$(RESET)"
	@echo "Run 'make run-service' or 'make run-admin' to start an application"

dev-service: infra-up ## Start development with Service API
	@echo "$(GREEN)Waiting for infrastructure to be ready...$(RESET)"
	@sleep 10
	@$(MAKE) run-service PROFILE=dev

dev-admin: infra-up ## Start development with Admin API
	@echo "$(GREEN)Waiting for infrastructure to be ready...$(RESET)"
	@sleep 10
	@$(MAKE) run-admin PROFILE=dev

#==============================================================================
# Database
#==============================================================================
db-connect: ## Connect to PostgreSQL
	@echo "$(GREEN)Connecting to PostgreSQL...$(RESET)"
	docker exec -it postgres psql -U template -d template

db-migrate: ## Run database migrations (if using Flyway)
	@echo "$(GREEN)Running database migrations...$(RESET)"
	$(GRADLE) flywayMigrate || echo "Flyway not configured"

#==============================================================================
# Docker Build (Production)
#==============================================================================
docker-build-service: build ## Build Service Docker image
	@echo "$(GREEN)Building Service Docker image...$(RESET)"
	docker build -t template-service:latest -f apps/service/Dockerfile .

docker-build-admin: build ## Build Admin Docker image
	@echo "$(GREEN)Building Admin Docker image...$(RESET)"
	docker build -t template-admin:latest -f apps/admin/Dockerfile .

#==============================================================================
# Utilities
#==============================================================================
deps: ## Show dependency tree
	$(GRADLE) dependencies --configuration compileClasspath

deps-updates: ## Check for dependency updates
	$(GRADLE) dependencyUpdates

version: ## Show project version
	@$(GRADLE) -q printVersion 2>/dev/null || echo "Version task not configured"

idea: ## Generate IntelliJ IDEA project files
	$(GRADLE) idea
