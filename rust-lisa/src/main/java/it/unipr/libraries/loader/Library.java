package it.unipr.libraries.loader;

import it.unipr.libraries.LibrarySpecificationParser.LibraryCreationException;
import it.unive.lisa.program.CodeUnit;
import it.unive.lisa.program.Global;
import it.unive.lisa.program.Program;
import it.unive.lisa.program.cfg.CodeLocation;
import java.util.ArrayList;
import java.util.List;

/**
 * A library of a library specification: the functions and the constants of a
 * module outside the crate (e.g., {@code std::cmp}, written {@code std.cmp}),
 * whose unit is named after its path, as the calls qualified by it (e.g.,
 * {@code std::cmp::max(a, b)}, or {@code max(a, b)} after
 * {@code use std::cmp::max;}).
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 */
public class Library {

	private final CodeLocation location;

	private final String name;

	private final String module;

	private final List<Method> methods = new ArrayList<>();

	private final List<Field> fields = new ArrayList<>();

	/**
	 * Builds the library.
	 *
	 * @param location the location of the library in the specification
	 * @param name     the path of the module of the library (e.g.,
	 *                     {@code std::cmp})
	 * @param module   the module that the library stands for, as written in its
	 *                     {@code location} (e.g., {@code std.cmp})
	 */
	public Library(CodeLocation location, String name, String module) {
		this.location = location;
		this.name = name;
		this.module = module;
	}

	/**
	 * Yields the path of the module of the library (e.g., {@code std::cmp}).
	 *
	 * @return the path
	 */
	public String getName() {
		return name;
	}

	/**
	 * Yields the module that the library stands for, as written in its
	 * {@code location} (e.g., {@code std.cmp}).
	 *
	 * @return the module
	 */
	public String getModule() {
		return module;
	}

	/**
	 * Yields the functions of the library, where those of the specification are
	 * added.
	 *
	 * @return the functions
	 */
	public List<Method> getMethods() {
		return methods;
	}

	/**
	 * Yields the constants of the library, where those of the specification are
	 * added.
	 *
	 * @return the constants
	 */
	public List<Field> getFields() {
		return fields;
	}

	/**
	 * Adds the unit of this library, with its functions and constants, to the
	 * given program.
	 *
	 * @param program the program
	 *
	 * @return the unit
	 *
	 * @throws LibraryCreationException if the library has an instance method or
	 *                                      field
	 */
	public CodeUnit toLiSAUnit(Program program) {
		CodeUnit unit = new CodeUnit(location, program, name);
		program.addUnit(unit);
		for (Method method : methods) {
			if (method.isInstance())
				throw new LibraryCreationException(
						"A function of library " + name + " cannot be an instance method: " + method);
			unit.addCodeMember(method.toLiSACfg(unit));
		}
		for (Field field : fields) {
			Global global = field.toLiSAObject(unit);
			if (global.isInstance())
				throw new LibraryCreationException(
						"A constant of library " + name + " cannot be an instance field: " + field);
			unit.addGlobal(global);
		}
		return unit;
	}

	@Override
	public String toString() {
		return "library " + name;
	}
}
