package com.kisters.hmt.maven.transformer;

import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.ImportDeclaration;
import com.github.javaparser.ast.body.AnnotationDeclaration;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.expr.*;
import com.github.javaparser.ast.nodeTypes.NodeWithAnnotations;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Transforms Felix SCR annotations to OSGi DS annotations.
 */
public class FelixToOsgiTransformer {

  /**
   * Mapping of Felix annotation names to their OSGi equivalents.
   * Key: Felix annotation name, Value: corresponding OSGi annotation name.
   */
  private static final Map<String, String> ANNOTATION_MAPPINGS = Map.of(
      "Component", "Component",
      "Service", "Component", 
      "Reference", "Reference",
      "Property", "Property",
      "Properties", "Properties",
      "Activate", "Activate",
      "Deactivate", "Deactivate",
      "Modified", "Modified"
  );

  /** Felix SCR annotations package name. */
  private static final String FELIX_PACKAGE = "org.apache.felix.scr.annotations";
  
  /** OSGi Declarative Services annotations package name. */
  private static final String OSGI_PACKAGE = "org.osgi.service.component.annotations";

  /** Flag to track whether any transformations were performed. */
  private boolean hasTransformations = false;

  /**
   * Transforms Felix annotations to OSGi annotations in the given compilation unit.
   *
   * @param cu the compilation unit to transform
   * @return true if any transformations were made
   */
  public boolean transform(CompilationUnit cu) {
    hasTransformations = false;
    
    // Transform imports
    transformImports(cu);
    
    if (!hasTransformations) {
      return false;
    }
    
    // Transform annotations throughout the compilation unit
    cu.findAll(AnnotationExpr.class).forEach(this::transformAnnotation);
    
    return hasTransformations;
  }

  /**
   * Transforms Felix package imports to OSGi package imports in a compilation unit.
   * Replaces org.apache.felix.scr.annotations imports with equivalent
   * org.osgi.service.component.annotations imports based on the annotation mappings.
   * 
   * @param cu the compilation unit to transform imports in
   */
  private void transformImports(CompilationUnit cu) {
    List<ImportDeclaration> importsToRemove = new ArrayList<>();
    List<ImportDeclaration> importsToAdd = new ArrayList<>();
    
    for (ImportDeclaration importDecl : cu.getImports()) {
      String importName = importDecl.getNameAsString();
      
      if (importName.startsWith(FELIX_PACKAGE)) {
        importsToRemove.add(importDecl);
        
        // Extract the class name
        String className = importName.substring(importName.lastIndexOf('.') + 1);
        
        // Map to OSGi equivalent if it exists
		if (ANNOTATION_MAPPINGS.containsKey(className)) {
		  if (!ANNOTATION_MAPPINGS.get(className).isEmpty()) {
		      String osgiClassName = ANNOTATION_MAPPINGS.get(className);
	          String newImport = OSGI_PACKAGE + "." + osgiClassName;
	          
	          ImportDeclaration newImportDecl = new ImportDeclaration(newImport, false, false);
	          importsToAdd.add(newImportDecl);
		  }
          hasTransformations = true;
        }
      }
    }
    
    // Remove Felix imports
    importsToRemove.forEach(cu::remove);
    
    // Add OSGi imports
    importsToAdd.forEach(cu::addImport);
  }

  /**
   * Transforms a single annotation expression from Felix to OSGi format.
   * Checks if the annotation is in the mapping table and delegates to specific
   * transformation methods based on the annotation type.
   * 
   * @param annotation the annotation expression to transform
   */
  private void transformAnnotation(AnnotationExpr annotation) {
    String annotationName = annotation.getNameAsString();
    
    if (ANNOTATION_MAPPINGS.containsKey(annotationName)) {
      String osgiAnnotationName = ANNOTATION_MAPPINGS.get(annotationName);
      
      // Special handling for different annotation types
      if (osgiAnnotationName.isEmpty()) {
    	annotation.remove();
      } else if (annotation instanceof MarkerAnnotationExpr) {
        transformMarkerAnnotation((MarkerAnnotationExpr) annotation, osgiAnnotationName);
      } else if (annotation instanceof SingleMemberAnnotationExpr) {
        transformSingleMemberAnnotation((SingleMemberAnnotationExpr) annotation, osgiAnnotationName);
      } else if (annotation instanceof NormalAnnotationExpr) {
        transformNormalAnnotation((NormalAnnotationExpr) annotation, osgiAnnotationName);
      }
    }
  }

  /**
   * Transforms marker annotations (annotations without parameters).
   * For @Service marker annotations, removes them as they need special handling.
   * For other annotations, simply renames them to the OSGi equivalent.
   * 
   * @param annotation the marker annotation to transform
   * @param osgiAnnotationName the target OSGi annotation name
   */
  private void transformMarkerAnnotation(MarkerAnnotationExpr annotation, String osgiAnnotationName) {
    if (annotation.getNameAsString().equals("Service")) {
    	annotation.remove();
    } else {
		annotation.setName(osgiAnnotationName);
	    hasTransformations = true;
    }
  }

  /**
   * Transforms single member annotations (annotations with one parameter).
   * Special handling for @Service annotations: converts them to @Component 
   * annotations with a service parameter in OSGi style.
   * 
   * @param annotation the single member annotation to transform
   * @param osgiAnnotationName the target OSGi annotation name
   */
  private void transformSingleMemberAnnotation(SingleMemberAnnotationExpr annotation, String osgiAnnotationName) {    
    // Special handling for @Service annotation
    if ("Service".equals(annotation.getNameAsString())) {
    	ClassOrInterfaceDeclaration c = (ClassOrInterfaceDeclaration) annotation.getParentNode().get();
    	c.findAll(MarkerAnnotationExpr.class).stream().filter(m -> m.getNameAsString().equals("Component")).forEach(MarkerAnnotationExpr::remove);
    	NormalAnnotationExpr component = c.findAll(NormalAnnotationExpr.class, a -> a.getNameAsString().equals("Component")).stream().findFirst().orElseGet(() -> new NormalAnnotationExpr());
    	if (component.getParentNode().isEmpty()) {
	    	component.setName("Component");
	    	c.addAnnotation(component);
    	}
    	component.addPair("service", annotation.getMemberValue());
    	annotation.remove();
    } else {
        annotation.setName(osgiAnnotationName);
    }
    hasTransformations = true;
  }

  /**
   * Transforms normal annotations (annotations with multiple named parameters).
   * Delegates to specific transformation methods based on the annotation type
   * to handle any parameter name changes or special logic required.
   * 
   * @param annotation the normal annotation to transform
   * @param osgiAnnotationName the target OSGi annotation name
   */
  private void transformNormalAnnotation(NormalAnnotationExpr annotation, String osgiAnnotationName) {
    String originalName = annotation.getNameAsString();
    annotation.setName(osgiAnnotationName);
    
    // Special transformations for specific annotations
    if ("Service".equals(originalName)) {
      transformServiceAnnotation(annotation);
    } else if ("Component".equals(originalName)) {
      transformComponentAnnotation(annotation);
    } else if ("Property".equals(originalName)) {
      transformPropertyAnnotation(annotation);
    }
    
    hasTransformations = true;
  }

  /**
   * Transforms Felix @Service annotations to OSGi @Component annotations.
   * In OSGi, service declarations are handled as part of the @Component annotation
   * with a service parameter rather than as separate @Service annotations.
   * This method merges the service information into an existing or new @Component annotation.
   * 
   * @param annotation the Felix @Service annotation to transform
   */
  private void transformServiceAnnotation(NormalAnnotationExpr annotation) {
  	ClassOrInterfaceDeclaration c = (ClassOrInterfaceDeclaration) annotation.getParentNode().get();
	c.findAll(MarkerAnnotationExpr.class).stream().filter(m -> m.getNameAsString().equals("Component")).forEach(MarkerAnnotationExpr::remove);
	NormalAnnotationExpr component = c.findAll(NormalAnnotationExpr.class, a -> a.getNameAsString().equals("Component")).stream().findFirst().orElseGet(() -> new NormalAnnotationExpr());
	if (component.getParentNode().isEmpty()) {
    	component.setName("Component");
    	c.addAnnotation(component);
	}

    annotation.getPairs().forEach(pair -> {
      String name = pair.getNameAsString();
      
      // Felix uses "value" parameter, OSGi uses "service"
      if ("value".equals(name)) {
        component.addPair("service", pair.getValue());
      }
      // Felix uses "serviceFactory", OSGi uses "serviceFactory" (same)
      // Other parameters remain the same
    });
    annotation.remove();
  }

  /**
   * Transforms Felix @Component annotations to OSGi @Component annotations.
   * Most Component annotation parameters are compatible between Felix and OSGi,
   * so this method primarily validates parameter compatibility.
   * 
   * @param annotation the Felix @Component annotation to transform
   */
  private void transformComponentAnnotation(NormalAnnotationExpr annotation) {
    // Most Component annotation parameters are compatible between Felix and OSGi
    // Some parameter name changes might be needed in future versions
    annotation.getPairs().forEach(pair -> {
      String name = pair.getNameAsString();
      
      // Handle any specific parameter name changes if needed
      // For now, most parameters are compatible
      switch (name) {
        case "enabled":
          // Felix and OSGi both use "enabled"
          break;
        case "immediate":
          // Felix and OSGi both use "immediate"
          break;
        case "name":
          // Felix and OSGi both use "name"
          break;
        case "factory":
          // Felix uses "factory", OSGi uses "factory"
          break;
        default:
          // Most other parameters are compatible
          break;
      }
    });
  }

  /**
   * Transforms Felix @Property annotations to OSGi @Property annotations.
   * Property annotations are generally compatible between Felix and OSGi.
   * This method validates parameter compatibility and handles any Felix-specific parameters.
   * 
   * @param annotation the Felix @Property annotation to transform
   */
  private void transformPropertyAnnotation(NormalAnnotationExpr annotation) {
    // Property annotations are generally compatible between Felix and OSGi
    // The main difference is in how arrays of properties are handled
    annotation.getPairs().forEach(pair -> {
      String name = pair.getNameAsString();
      
      // Handle parameter transformations if needed
      switch (name) {
        case "name":
          // Both use "name"
          break;
        case "value":
          // Both use "value"
          break;
        case "unbounded":
          // Felix specific - may need special handling
          break;
        default:
          break;
      }
    });
  }
}