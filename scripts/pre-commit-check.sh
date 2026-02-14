#!/bin/bash

# Pre-commit check script for Android RSS Reader
# This script runs all architecture guardrail checks before commit

set -e

echo "========================================"
echo "Android RSS Reader - Pre-commit Checks"
echo "========================================"
echo ""

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# Function to print status
print_status() {
    if [ $1 -eq 0 ]; then
        echo -e "${GREEN}✓${NC} $2"
    else
        echo -e "${RED}✗${NC} $2"
        exit 1
    fi
}

# Step 1: Run dependency direction checks
echo -e "${YELLOW}Step 1: Checking Architecture Dependencies${NC}"
echo "----------------------------------------"
./gradlew checkArchitectureDependencies --no-daemon
print_status $? "Architecture dependency checks"
echo ""

# Step 2: Run code style checks
echo -e "${YELLOW}Step 2: Checking Code Style (Detekt)${NC}"
echo "----------------------------------------"
./gradlew checkCodeStyle --no-daemon
print_status $? "Code style checks"
echo ""

# Step 3: Run unit tests
echo -e "${YELLOW}Step 3: Running Unit Tests${NC}"
echo "----------------------------------------"
./gradlew test --no-daemon
print_status $? "Unit tests"
echo ""

# All checks passed
echo "========================================"
echo -e "${GREEN}All pre-commit checks passed!${NC}"
echo "========================================"
echo ""
echo "You can now commit your changes."