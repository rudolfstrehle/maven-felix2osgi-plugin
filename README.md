# Felix to OSGi Annotations Maven Plugin

A Maven plugin that automatically refactors Java code by converting Apache Felix SCR annotations to OSGi Declarative Services annotations.

## Overview

This plugin helps migrate OSGi components from the legacy Apache Felix SCR annotations (`org.apache.felix.scr.annotations.*`) to the standard OSGi Declarative Services annotations (`org.osgi.service.component.annotations.*`).

## Supported Transformations

The plugin converts the following Felix annotations to their OSGi equivalents:

| Felix Annotation | OSGi Annotation | Notes |
|------------------|-----------------|-------|
| `@Component` | `@Component` | Parameters preserved |
| `@Service` | `@ServiceProvider` | `value` parameter becomes `service` |
| `@Reference` | `@Reference` | Parameters preserved |
| `@Property` | `@Property` | Parameters preserved |
| `@Properties` | `@Properties` | Parameters preserved |
| `@Activate` | `@Activate` | Parameters preserved |
| `@Deactivate` | `@Deactivate` | Parameters preserved |
| `@Modified` | `@Modified` | Parameters preserved |

## Requirements

- Java 11 or higher
- Maven 3.6.3 or higher

## Usage

### Basic Configuration

Add the plugin to your project's `pom.xml`:

```xml
<build>
  <plugins>
    <plugin>
      <groupId>com.kisters.hmt</groupId>
      <artifactId>felix-to-osgi-maven-plugin</artifactId>
      <version>1.0.0-SNAPSHOT</version>
      <executions>
        <execution>
          <goals>
            <goal>refactor</goal>
          </goals>
        </execution>
      </executions>
    </plugin>
  </plugins>
</build>
```

### Configuration Options

The plugin supports the following configuration parameters:

```xml
<plugin>
  <groupId>com.kisters.hmt</groupId>
  <artifactId>felix-to-osgi-maven-plugin</artifactId>
  <version>1.0.0-SNAPSHOT</version>
  <configuration>
    <!-- Source directory to process (default: ${project.build.sourceDirectory}) -->
    <sourceDirectory>src/main/java</sourceDirectory>
    
    <!-- File patterns to include (default: **/*.java) -->
    <includes>
      <include>**/*.java</include>
    </includes>
    
    <!-- File patterns to exclude -->
    <excludes>
      <exclude>**/generated/**</exclude>
      <exclude>**/test/**</exclude>
    </excludes>
    
    <!-- Perform dry run without modifying files (default: false) -->
    <dryRun>false</dryRun>
  </configuration>
</plugin>
```

### Manual Execution

You can also run the plugin manually:

```bash
# Perform the refactoring
mvn felix-to-osgi:refactor

# Dry run to see what would be changed
mvn felix-to-osgi:refactor -DdryRun=true
```

## Examples

### Before Transformation

```java
package com.example.service;

import org.apache.felix.scr.annotations.Component;
import org.apache.felix.scr.annotations.Service;
import org.apache.felix.scr.annotations.Property;
import org.apache.felix.scr.annotations.Reference;

@Component(immediate = true, name = "example.service")
@Service(ExampleService.class)
@Property(name = "service.description", value = "Example Service Implementation")
public class ExampleServiceImpl implements ExampleService {

    @Reference
    private ConfigurationAdmin configAdmin;

    @Reference(cardinality = ReferenceCardinality.MULTIPLE)
    private List<EventHandler> eventHandlers;

    // Implementation methods...
}
```

### After Transformation

```java
package com.example.service;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.ServiceProvider;
import org.osgi.service.component.annotations.Property;
import org.osgi.service.component.annotations.Reference;

@Component(immediate = true, name = "example.service")
@ServiceProvider(service = ExampleService.class)
@Property(name = "service.description", value = "Example Service Implementation")
public class ExampleServiceImpl implements ExampleService {

    @Reference
    private ConfigurationAdmin configAdmin;

    @Reference(cardinality = ReferenceCardinality.MULTIPLE)
    private List<EventHandler> eventHandlers;

    // Implementation methods...
}
```

## Key Transformation Details

### Import Statements
- All Felix imports (`org.apache.felix.scr.annotations.*`) are replaced with OSGi imports (`org.osgi.service.component.annotations.*`)
- Non-Felix imports are preserved unchanged

### Service Annotation
- Felix `@Service(SomeService.class)` becomes OSGi `@ServiceProvider(service = SomeService.class)`
- Felix `@Service({Service1.class, Service2.class})` becomes OSGi `@ServiceProvider(service = {Service1.class, Service2.class})`

### Component Annotation
- Most parameters are compatible between Felix and OSGi
- The transformation preserves all existing parameters

### Property Annotations
- Property annotations are generally compatible between Felix and OSGi
- All parameters are preserved during transformation

## Building the Plugin

To build the plugin from source:

```bash
git clone <repository-url>
cd felix-to-osgi-maven-plugin
mvn clean install
```

## Testing

Run the test suite:

```bash
mvn test
```

The plugin includes comprehensive unit tests that verify:
- Import transformation
- Annotation transformation
- Parameter preservation
- Multiple annotation handling
- Edge cases and error scenarios

## Troubleshooting

### Common Issues

1. **Build fails with parsing errors**: Ensure your source code compiles successfully before running the plugin.

2. **Some files not processed**: Check the `includes` and `excludes` patterns in your configuration.

3. **Unexpected transformations**: Use the `dryRun` option to preview changes before applying them.

### Logging

The plugin provides detailed logging during execution. Use Maven's `-X` flag for debug output:

```bash
mvn felix-to-osgi:refactor -X
```

## Contributing

Contributions are welcome! Please:

1. Fork the repository
2. Create a feature branch
3. Add tests for new functionality
4. Ensure all tests pass
5. Submit a pull request

## License

This project is licensed under the [Apache License 2.0](LICENSE).

## Support

For questions, issues, or feature requests, please create an issue in the project repository.