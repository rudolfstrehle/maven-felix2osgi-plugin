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

  private static final String FELIX_PACKAGE = "org.apache.felix.scr.annotations";
  private static final String OSGI_PACKAGE = "org.osgi.service.component.annotations";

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

  private void transformMarkerAnnotation(MarkerAnnotationExpr annotation, String osgiAnnotationName) {
    if (annotation.getNameAsString().equals("Service")) {
    	annotation.remove();
    } else {
		annotation.setName(osgiAnnotationName);
	    hasTransformations = true;
    }
  }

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