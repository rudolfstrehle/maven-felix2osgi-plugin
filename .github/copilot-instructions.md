# Copilot Instructions for Felix to OSGi Maven Plugin

## Code Style and Formatting

### Indentation
- Use **2 spaces** for indentation, never tabs
- Maintain consistent indentation throughout all Java files
- Apply the same 2-space rule to XML files (pom.xml, configuration files)

### Clean Code Principles
- Write self-documenting code with clear, descriptive variable and method names
- Keep methods small and focused on a single responsibility
- Use meaningful comments only when the code intent is not obvious
- Follow Java naming conventions (camelCase for variables/methods, PascalCase for classes)
- Organize imports and remove unused imports

## Project-Specific Guidelines

### Maven Plugin Development
- Follow Maven plugin conventions and annotations
- Use proper `@Parameter` annotations with appropriate defaults
- Implement proper error handling and logging using `getLog()`
- Maintain backward compatibility in plugin configuration

### Java AST Transformation
- When working with JavaParser AST manipulation:
  - Handle edge cases gracefully (malformed code, missing nodes)
  - Preserve existing code structure and formatting where possible
  - Use visitor patterns for complex traversals
  - Test transformations thoroughly with various input scenarios

### Felix to OSGi Conversion Logic
- Maintain accuracy in annotation mapping between Felix and OSGi
- Preserve all annotation parameters during transformation
- Handle both simple and complex annotation forms (marker, single-value, multi-value)
- Ensure import statements are updated correctly

## Code Quality Standards

### Error Handling
- Use proper exception handling with meaningful error messages
- Log appropriate information for debugging and user feedback
- Fail gracefully with helpful error messages for end users

### Testing
- Write comprehensive unit tests for all transformation logic
- Include edge cases and error scenarios in tests
- Use meaningful test names that describe the scenario being tested
- Mock external dependencies appropriately

### Documentation
- Maintain clear JavaDoc comments for public methods and classes
- Include parameter descriptions and return value documentation
- Document any complex transformation logic or edge cases
- Keep README.md up to date with usage examples
- Private members typically should not have private members

## File Organization

### Package Structure
- Keep related classes in appropriate packages
- Separate transformation logic from Maven plugin logic
- Use clear package naming that reflects functionality

### Dependencies
- Minimize external dependencies where possible
- Use well-established, stable libraries
- Keep dependency versions up to date and secure

## Performance Considerations

- Optimize file processing for large codebases
- Use efficient data structures for mappings and collections
- Avoid unnecessary object creation in transformation loops
- Consider memory usage when processing large numbers of files

## Git Practices

- Write clear, descriptive commit messages
- Keep commits focused and atomic
- Use appropriate branch naming conventions
- Include relevant issue numbers in commit messages
