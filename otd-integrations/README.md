# otd-integrations

Gradle aggregation project for optional third-party adapters. This parent project contains no Java runtime code.

Each child is an independently buildable adapter module. It compiles against `otd-api` using `compileOnly`; the running OTD plugin owns the SPI classes. A child may add its matching third-party API as `compileOnly`, but must not introduce that dependency into core modules or the main plugin runtime.

Adapters are not bundled into `otd-plugin`. Their absence must never prevent the base plugin from enabling.
