/**
 * Copyright © 2010-2020 Nokia
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.jsonschema2pojo.integration.config;

import static org.hamcrest.MatcherAssert.*;
import static org.hamcrest.Matchers.*;

import java.io.File;
import java.io.IOException;
import java.io.StringReader;
import java.util.HashMap;
import java.util.Map;

import org.apache.maven.model.Model;
import org.apache.maven.model.io.xpp3.MavenXpp3Reader;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.project.MavenProject;
import org.codehaus.plexus.util.xml.pull.XmlPullParserException;
import org.jsonschema2pojo.integration.util.TestableJsonschema2PojoMojo;
import org.jsonschema2pojo.maven.Jsonschema2PojoMojo;
import org.jsonschema2pojo.util.JavaVersion;
import org.jsonschema2pojo.util.URLUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The Maven plugin detects targetVersion from the project when it is not
 * configured. These tests read a pom with Maven's own reader, so the plugin
 * sees plugin configuration exactly as Maven supplies it.
 */
public class TargetVersionDetectionIT {

    private static final String COMPILER_SOURCE = "<source>1.8</source><target>1.8</target>";
    private static final String COMPILER_RELEASE = "<release>11</release>";

    @TempDir
    File outputDirectory;

    @Test
    public void compilerPluginSourceIsUsed() throws MojoExecutionException {
        assertThat(detectTargetVersion(null, "", COMPILER_SOURCE), is("1.8"));
    }

    @Test
    public void compilerPluginReleaseIsUsed() throws MojoExecutionException {
        assertThat(detectTargetVersion(null, "", COMPILER_RELEASE), is("11"));
    }

    @Test
    public void compilerPluginSourceIsPreferredToCompilerPluginRelease() throws MojoExecutionException {
        assertThat(detectTargetVersion(null, "", COMPILER_SOURCE + COMPILER_RELEASE), is("1.8"));
    }

    @Test
    public void compilerSourcePropertyIsPreferredToCompilerPluginConfiguration() throws MojoExecutionException {
        assertThat(detectTargetVersion(null, "<maven.compiler.source>9</maven.compiler.source>", COMPILER_RELEASE), is("9"));
    }

    @Test
    public void compilerReleasePropertyIsPreferredToCompilerPluginConfiguration() throws MojoExecutionException {
        assertThat(detectTargetVersion(null, "<maven.compiler.release>9</maven.compiler.release>", COMPILER_SOURCE), is("9"));
    }

    @Test
    public void configuredTargetVersionIsPreferredToEverythingElse() throws MojoExecutionException {
        assertThat(detectTargetVersion("10", "<maven.compiler.source>9</maven.compiler.source>", COMPILER_RELEASE), is("10"));
    }

    @Test
    public void jvmVersionIsUsedWhenTheProjectSaysNothing() throws MojoExecutionException {
        assertThat(detectTargetVersion(null, "", ""), is(JavaVersion.parse(System.getProperty("java.version"))));
    }

    private String detectTargetVersion(String targetVersion, String properties, String compilerPluginConfiguration) throws MojoExecutionException {

        String pom = "<project>"
                + "<modelVersion>4.0.0</modelVersion>"
                + "<groupId>com.example</groupId><artifactId>example</artifactId><version>1</version>"
                + "<properties>" + properties + "</properties>"
                + "<build><plugins><plugin>"
                + "<artifactId>maven-compiler-plugin</artifactId>"
                + "<configuration>" + compilerPluginConfiguration + "</configuration>"
                + "</plugin></plugins></build>"
                + "</project>";

        Map<String, Object> configValues = new HashMap<>();
        configValues.put("project", new MavenProject(readModel(pom)));
        configValues.put("sourceDirectory", URLUtil.getFileFromURL(getClass().getResource("/schema/properties/primitiveProperties.json")).getPath());
        configValues.put("outputDirectory", outputDirectory);
        configValues.put("targetPackage", "com.example");
        if (targetVersion != null) {
            configValues.put("targetVersion", targetVersion);
        }

        Jsonschema2PojoMojo mojo = new TestableJsonschema2PojoMojo().configure(configValues);
        mojo.execute();

        return mojo.getTargetVersion();
    }

    private static Model readModel(String pom) {
        try {
            return new MavenXpp3Reader().read(new StringReader(pom));
        } catch (IOException | XmlPullParserException e) {
            throw new IllegalArgumentException("Could not read the pom for this test: " + pom, e);
        }
    }

}
