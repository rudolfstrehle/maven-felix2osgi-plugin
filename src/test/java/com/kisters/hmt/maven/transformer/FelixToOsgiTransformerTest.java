package com.kisters.hmt.maven.transformer;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ast.CompilationUnit;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

public class FelixToOsgiTransformerTest {

  private FelixToOsgiTransformer transformer;
  private JavaParser parser;

  @Before
  public void setUp() {
    transformer = new FelixToOsgiTransformer();
    parser = new JavaParser();
  }

  @Test
  public void testTransformImports() {
    String sourceCode = """
        package com.example;
        
        import org.apache.felix.scr.annotations.Component;
        import org.apache.felix.scr.annotations.Service;
        import org.apache.felix.scr.annotations.Property;
        import java.util.List;
        
        public class TestClass {
        }
        """;

    CompilationUnit cu = parser.parse(sourceCode).getResult().orElseThrow();
    boolean transformed = transformer.transform(cu);

    assertTrue("Should have transformations", transformed);
    
    String result = cu.toString();
    assertTrue("Should contain OSGi import", result.contains("org.osgi.service.component.annotations.Component"));
    assertTrue("Should contain OSGi Property import", result.contains("org.osgi.service.component.annotations.Property"));
    assertFalse("Should not contain Felix imports", result.contains("org.apache.felix.scr.annotations"));
    assertTrue("Should preserve other imports", result.contains("java.util.List"));
  }

  @Test
  public void testTransformComponentAnnotation() {
    String sourceCode = """
        package com.example;
        
        import org.apache.felix.scr.annotations.Component;
        
        @Component(name = "test.component", immediate = true)
        public class TestComponent {
        }
        """;

    CompilationUnit cu = parser.parse(sourceCode).getResult().orElseThrow();
    boolean transformed = transformer.transform(cu);

    assertTrue("Should have transformations", transformed);
    
    String result = cu.toString();
    assertTrue("Should contain OSGi Component annotation", result.contains("@Component(name = \"test.component\", immediate = true)"));
    assertTrue("Should contain OSGi import", result.contains("org.osgi.service.component.annotations.Component"));
  }

  @Test
  public void testTransformServiceAnnotation() {
    String sourceCode = """
        package com.example;
        
        import org.apache.felix.scr.annotations.Service;
        
        @Service(TestService.class)
        public class TestComponent implements TestService {
        }
        """;

    CompilationUnit cu = parser.parse(sourceCode).getResult().orElseThrow();
    boolean transformed = transformer.transform(cu);

    assertTrue("Should have transformations", transformed);
    
    String result = cu.toString();
    assertTrue("Should transform value to service parameter", result.contains("service = TestService.class"));
    assertTrue("Should contain OSGi import", result.contains("org.osgi.service.component.annotations.Component"));
  }

  @Test
  public void testTransformPropertyAnnotation() {
    String sourceCode = """
        package com.example;
        
        import org.apache.felix.scr.annotations.Property;
        
        public class TestComponent {
          @Property(name = "service.description", value = "Test Service")
          private String description;
        }
        """;

    CompilationUnit cu = parser.parse(sourceCode).getResult().orElseThrow();
    boolean transformed = transformer.transform(cu);

    assertTrue("Should have transformations", transformed);
    
    String result = cu.toString();
    assertTrue("Should contain OSGi Property annotation", result.contains("@Property(name = \"service.description\", value = \"Test Service\")"));
    assertTrue("Should contain OSGi import", result.contains("org.osgi.service.component.annotations.Property"));
  }

  @Test
  public void testTransformServiceValueAnnotation() {
    String sourceCode = """
        package com.example;
        
        import org.apache.felix.scr.annotations.Component;
        import org.apache.felix.scr.annotations.Service;
        
        @Component(immediate = true)
        @Service(value = {TestService.class, AnotherService.class})
        public class TestComponent implements TestService, AnotherService {
        }
        """;

    CompilationUnit cu = parser.parse(sourceCode).getResult().orElseThrow();
    boolean transformed = transformer.transform(cu);

    assertTrue("Should have transformations", transformed);
    
    String result = cu.toString();
    assertTrue("Should contain OSGi Component", result.contains("@Component"));
    assertTrue("Should contain immediate", result.contains("immediate = true"));
    assertTrue("Should contain service parameter", result.contains("service = { TestService.class, AnotherService.class }"));
    assertFalse("Should not contain Felix imports", result.contains("org.apache.felix.scr.annotations"));
  }


  @Test
  public void testTransformMultipleAnnotations() {
    String sourceCode = """
        package com.example;
        
        import org.apache.felix.scr.annotations.Component;
        import org.apache.felix.scr.annotations.Service;
        import org.apache.felix.scr.annotations.Property;
        import org.apache.felix.scr.annotations.Reference;
        
        @Component(immediate = true)
        @Service({TestService.class, AnotherService.class})
        @Property(name = "service.description", value = "Test Service")
        public class TestComponent implements TestService, AnotherService {
        
          @Reference
          private SomeDependency dependency;
        }
        """;

    CompilationUnit cu = parser.parse(sourceCode).getResult().orElseThrow();
    boolean transformed = transformer.transform(cu);

    assertTrue("Should have transformations", transformed);
    
    String result = cu.toString();
    assertTrue("Should contain OSGi Component", result.contains("@Component"));
    assertTrue("Should contain immediate", result.contains("immediate = true"));
    assertTrue("Should contain service parameter", result.contains("service = { TestService.class, AnotherService.class }"));
    assertTrue("Should contain OSGi Property", result.contains("@Property(name = \"service.description\", value = \"Test Service\")"));
    assertTrue("Should contain OSGi Reference", result.contains("@Reference"));
    assertFalse("Should not contain Felix imports", result.contains("org.apache.felix.scr.annotations"));
  }

  @Test
  public void testNoTransformationNeeded() {
    String sourceCode = """
        package com.example;
        
        import org.osgi.service.component.annotations.Component;
        
        @Component
        public class TestComponent {
        }
        """;

    CompilationUnit cu = parser.parse(sourceCode).getResult().orElseThrow();
    boolean transformed = transformer.transform(cu);

    assertFalse("Should not have transformations", transformed);
  }

  @Test
  public void testMarkerAnnotations() {
    String sourceCode = """
        package com.example;
        
        import org.apache.felix.scr.annotations.Component;
        import org.apache.felix.scr.annotations.Service;
        
        @Component
        @Service
        public class TestComponent implements TestService {
        }
        """;

    CompilationUnit cu = parser.parse(sourceCode).getResult().orElseThrow();
    boolean transformed = transformer.transform(cu);

    assertTrue("Should have transformations", transformed);
    
    String result = cu.toString();
    assertTrue("Should contain OSGi Component marker", result.contains("@Component"));
    assertTrue("Should contain OSGi Component import", result.contains("org.osgi.service.component.annotations.Component"));
    assertEquals("Should have only one component marker", -1, result.indexOf(result.indexOf("Componment")+1));
  }
}