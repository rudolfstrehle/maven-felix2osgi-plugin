package com.kisters.hmt.maven;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.utils.SourceRoot;
import com.kisters.hmt.maven.transformer.FelixToOsgiTransformer;
import org.apache.maven.plugin.AbstractMojo;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugin.MojoFailureException;
import org.apache.maven.plugins.annotations.LifecyclePhase;
import org.apache.maven.plugins.annotations.Mojo;
import org.apache.maven.plugins.annotations.Parameter;
import org.apache.maven.project.MavenProject;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.Stream;

/**
 * Maven Mojo that converts Felix component annotations to OSGi annotations.
 */
@Mojo(name = "refactor", defaultPhase = LifecyclePhase.PROCESS_SOURCES)
public class FelixToOsgiMojo extends AbstractMojo {

  /**
   * The Maven project.
   */
  @Parameter(defaultValue = "${project}", readonly = true, required = true)
  private MavenProject project;

  /**
   * Source directory to process.
   */
  @Parameter(defaultValue = "${project.build.sourceDirectory}")
  private File sourceDirectory;

  /**
   * Include patterns for files to process.
   */
  @Parameter(defaultValue = "**/*.java")
  private List<String> includes;

  /**
   * Exclude patterns for files to skip.
   */
  @Parameter
  private List<String> excludes;

  /**
   * Whether to perform a dry run without modifying files.
   */
  @Parameter(defaultValue = "false")
  private boolean dryRun;

  /** The transformer instance responsible for converting Felix annotations to OSGi. */
  private final FelixToOsgiTransformer transformer = new FelixToOsgiTransformer();

  /**
   * Executes the Felix to OSGi annotation transformation process.
   * 
   * @throws MojoExecutionException if an error occurs during transformation
   * @throws MojoFailureException if the mojo fails to execute properly
   */
  @Override
  public void execute() throws MojoExecutionException, MojoFailureException {
    if (!sourceDirectory.exists()) {
      getLog().warn("Source directory does not exist: " + sourceDirectory.getAbsolutePath());
      return;
    }

    getLog().info("Starting Felix to OSGi annotation refactoring...");
    getLog().info("Source directory: " + sourceDirectory.getAbsolutePath());
    getLog().info("Dry run mode: " + dryRun);

    try {
      processSourceDirectory();
      getLog().info("Felix to OSGi annotation refactoring completed successfully.");
    } catch (IOException e) {
      throw new MojoExecutionException("Error processing source files", e);
    }
  }

  /**
   * Processes all Java files in the source directory for Felix to OSGi transformation.
   * Walks through the directory tree, identifies Java files, and applies transformations
   * where Felix annotations are found.
   * 
   * @throws IOException if an error occurs while reading or writing files
   */
  private void processSourceDirectory() throws IOException {
    Path sourcePath = sourceDirectory.toPath();
    JavaParser javaParser = new JavaParser();
    SourceRoot sourceRoot = new SourceRoot(sourcePath);

    int processedFiles = 0;
    int transformedFiles = 0;

    try (Stream<Path> paths = Files.walk(sourcePath)) {
      List<Path> javaFiles = paths
          .filter(Files::isRegularFile)
          .filter(path -> path.toString().endsWith(".java"))
          .filter(this::shouldIncludeFile)
          .toList();

      for (Path javaFile : javaFiles) {
        processedFiles++;
        
        try {
          CompilationUnit cu = javaParser.parse(javaFile).getResult().orElse(null);
          if (cu == null) {
            getLog().warn("Could not parse file: " + javaFile);
            continue;
          }

          boolean wasTransformed = transformer.transform(cu);
          
          if (wasTransformed) {
            transformedFiles++;
            getLog().info("Transformed: " + relativePath(sourcePath, javaFile));
            
            if (!dryRun) {
              // Write the transformed compilation unit back to the file
              Files.writeString(javaFile, cu.toString());
            }
          }
        } catch (Exception e) {
          getLog().error("Error processing file: " + javaFile, e);
        }
      }
    }

    getLog().info("Processed " + processedFiles + " files, transformed " + transformedFiles + " files.");
  }

  /**
   * Determines whether a file should be included in the transformation process
   * based on the configured include and exclude patterns.
   * 
   * @param path the file path to check
   * @return true if the file should be processed, false otherwise
   */
  private boolean shouldIncludeFile(Path path) {
    String relativePath = sourceDirectory.toPath().relativize(path).toString();
    
    // Check excludes first
    if (excludes != null) {
      for (String exclude : excludes) {
        if (matchesPattern(relativePath, exclude)) {
          return false;
        }
      }
    }
    
    // Check includes
    if (includes != null && !includes.isEmpty()) {
      for (String include : includes) {
        if (matchesPattern(relativePath, include)) {
          return true;
        }
      }
      return false;
    }
    
    return true;
  }

  /**
   * Performs simple pattern matching for file paths using glob-like patterns.
   * Supports wildcards: * matches any characters except path separators,
   * ** matches any characters including path separators.
   * 
   * @param path the file path to test
   * @param pattern the glob pattern to match against
   * @return true if the path matches the pattern, false otherwise
   */
  private boolean matchesPattern(String path, String pattern) {
    // Simple pattern matching - convert ** to .* and * to [^/]*
    String regex = pattern
        .replace("**", "DOUBLE_STAR")
        .replace("*", "[^/\\\\]*")
        .replace("DOUBLE_STAR", ".*");
    
    return path.matches(regex);
  }

  /**
   * Computes the relative path from a base path to a target path.
   * 
   * @param base the base path
   * @param target the target path
   * @return the relative path as a string
   */
  private String relativePath(Path base, Path target) {
    return base.relativize(target).toString();
  }
}