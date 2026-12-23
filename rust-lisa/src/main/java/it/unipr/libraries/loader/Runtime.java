package it.unipr.libraries.loader;

import java.util.ArrayList;
import java.util.List;

/**
 * The part of a library specification outside of its libraries: the classes of
 * the primitive types (e.g., {@code i32}).
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 */
public class Runtime {

	private final List<ClassDef> classes = new ArrayList<>();

	/**
	 * Builds the part of a specification, with no classes.
	 */
	public Runtime() {
		// the classes are added while reading the specification
	}

	/**
	 * Yields the classes, where those of the specification are added.
	 *
	 * @return the classes
	 */
	public List<ClassDef> getClasses() {
		return classes;
	}
}
