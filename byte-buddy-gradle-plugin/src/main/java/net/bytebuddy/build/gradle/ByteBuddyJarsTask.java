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

import net.bytebuddy.build.Plugin;
import net.bytebuddy.utility.QueueFactory;
import net.bytebuddy.utility.nullability.MaybeNull;
import org.gradle.api.tasks.Classpath;
import org.gradle.api.tasks.InputDirectory;
import org.gradle.api.tasks.InputFiles;
import org.gradle.api.tasks.Optional;
import org.gradle.api.tasks.OutputDirectory;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;
import javax.inject.Inject;
import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.Queue;

/**
 * A Byte Buddy task implementation that instruments multiple jars within a folder.
 */
public class ByteBuddyJarsTask extends AbstractByteBuddyTask {

    /**
     * The source directory containing the jars.
     */
    private File source;

    /**
     * The target directory to write the instrumented jars to.
     */
    private File target;

    /**
     * The class path to supply to the plugin engine.
     */
    private Iterable<File> classPath;

    /**
     * A set of classes that is used for discovery of plugins.
     */
    @MaybeNull
    private Iterable<File> discoverySet;

    /**
     * Creates a new task for instrumenting multiple jars.
     */
    @Inject
    @SuppressWarnings("this-escape")
    public ByteBuddyJarsTask() {
        new ByteBuddyJarsTaskExtension(null).configure(this);
    }

    @InputDirectory
    @PathSensitive(PathSensitivity.RELATIVE)
    public File getSource() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public void setSource(File source) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @OutputDirectory
    public File getTarget() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public void setTarget(File target) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @InputFiles
    @Classpath
    public Iterable<File> getClassPath() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public void setClassPath(Iterable<File> classPath) {
        throw new UnsupportedOperationException("STUB: not implemented");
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
    protected File source() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    protected File target() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    protected Iterable<File> classPath() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    @MaybeNull
    protected Iterable<File> discoverySet() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @TaskAction
    public void apply() throws IOException {
        throw new UnsupportedOperationException("STUB: not implemented");
    }
}
