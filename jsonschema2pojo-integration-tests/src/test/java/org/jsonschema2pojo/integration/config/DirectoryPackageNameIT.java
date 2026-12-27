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

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

import org.jsonschema2pojo.integration.util.Jsonschema2PojoRule;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

public class DirectoryPackageNameIT {

    @RegisterExtension public Jsonschema2PojoRule schemaRule = new Jsonschema2PojoRule();

    @Test
    public void shouldAllowDirectoryStartingWithDigitInPackageName() throws IOException, ClassNotFoundException {
        schemaRule.generate("/schema/directoryPackageName", "org.example");
        ClassLoader resultsClassLoader = schemaRule.compile();

        File numericDirectorySource = schemaRule.generated("org/example/_1dir/Myschema.java");
        assertThat(numericDirectorySource.exists(), is(true));
        assertThat(Files.readString(numericDirectorySource.toPath()), containsString("package org.example._1dir;"));

        File validDirectorySource = schemaRule.generated("org/example/dir1/Myschema.java");
        assertThat(validDirectorySource.exists(), is(true));
        assertThat(Files.readString(validDirectorySource.toPath()), containsString("package org.example.dir1;"));

        resultsClassLoader.loadClass("org.example._1dir.Myschema");
        resultsClassLoader.loadClass("org.example.dir1.Myschema");
    }

    @Test
    public void shouldPreserveValidDirectoryNameInPackageName() throws IOException {
        schemaRule.generate("/schema/directoryPackageName", "org.example");

        File generatedSource = schemaRule.generated("org/example/dir1/Myschema.java");
        assertThat(generatedSource.exists(), is(true));
        assertThat(Files.readString(generatedSource.toPath()), containsString("package org.example.dir1;"));
    }
}
