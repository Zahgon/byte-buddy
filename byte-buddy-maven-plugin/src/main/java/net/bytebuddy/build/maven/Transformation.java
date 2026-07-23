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
package net.bytebuddy.build.maven;

import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import net.bytebuddy.build.Plugin;
import net.bytebuddy.utility.nullability.MaybeNull;
import org.apache.maven.plugin.MojoExecutionException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A transformation specification to apply during the plugin's execution.
 */
@SuppressFBWarnings(value = "UWF_UNWRITTEN_PUBLIC_OR_PROTECTED_FIELD", justification = "Written to by Maven")
public class Transformation extends CoordinateConfiguration {

    /**
     * The fully-qualified name of the plugin type.
     */
    @MaybeNull
    public String plugin;

    /**
     * A list of arguments that are provided to the plugin for construction.
     */
    @MaybeNull
    public List<PluginArgument> arguments;

    public String getPlugin() throws MojoExecutionException {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public List<Plugin.Factory.UsingReflection.ArgumentResolver> makeArgumentResolvers() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }
}
