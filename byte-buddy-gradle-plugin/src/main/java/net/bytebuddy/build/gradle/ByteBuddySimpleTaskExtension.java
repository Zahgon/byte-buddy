/*
 * Copyright 2014 - Present Rafael Winterhalter
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package net.bytebuddy.build.gradle;

import net.bytebuddy.utility.nullability.MaybeNull;
import net.bytebuddy.utility.nullability.UnknownNull;
import org.gradle.api.Project;
import org.gradle.api.file.FileCollection;
import org.gradle.api.tasks.InputFiles;
import org.gradle.api.tasks.Optional;
import javax.inject.Inject;
import java.io.File;

/**
 * A Byte Buddy simple task extension.
 */
public class ByteBuddySimpleTaskExtension extends AbstractByteBuddyTaskExtension<ByteBuddySimpleTask> {

    /**
     * A set of classes that is used for discovery of plugins.
     */
    @MaybeNull
    private Iterable<File> discoverySet;

    /**
     * Creates a new Byte Buddy jar extension.
     *
     * @param project The current Gradle project.
     */
    @Inject
    public ByteBuddySimpleTaskExtension(@UnknownNull Project project) {
        super(project);
    }

    @MaybeNull
    @InputFiles
    @Optional
    public Iterable<File> getDiscoverySet() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public void setDiscoverySet(@MaybeNull Iterable<File> discoverySet) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    protected boolean isEmptyDiscovery() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    protected void doConfigure(ByteBuddySimpleTask task) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    protected void discoverySet(FileCollection fileCollection) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    protected Class<ByteBuddySimpleTask> toType() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }
}
