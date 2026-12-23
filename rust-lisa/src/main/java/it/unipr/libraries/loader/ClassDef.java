package it.unipr.libraries.loader;

import it.unive.lisa.program.ClassUnit;
import it.unive.lisa.program.Global;
import it.unive.lisa.program.Program;
import it.unive.lisa.program.cfg.CodeLocation;
import it.unive.lisa.program.cfg.NativeCFG;
import java.util.ArrayList;
import java.util.List;

/**
 * A class of a library specification: the methods and the constants of a
 * primitive type (e.g., {@code abs} of {@code i32}), named after it, that are
 * the methods of its values (see
 * {@link it.unipr.frontend.interprocedural.RustCallGraph#getReceiverCompilationUnit(it.unive.lisa.type.Type)}).
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 */
public class ClassDef {

	private final CodeLocation location;

	private final String name;

	private final List<Method> methods = new ArrayList<>();

	private final List<Field> fields = new ArrayList<>();

	/**
	 * Builds the class.
	 *
	 * @param location the location of the class in the specification
	 * @param name     the name of the class, that is the one of its primitive
	 *                     type (e.g., {@code i32})
	 */
	public ClassDef(CodeLocation location, String name) {
		this.location = location;
		this.name = name;
	}

	/**
	 * Yields the name of the class.
	 *
	 * @return the name
	 */
	public String getName() {
		return name;
	}

	/**
	 * Yields the methods of the class, where those of the specification are
	 * added.
	 *
	 * @return the methods
	 */
	public List<Method> getMethods() {
		return methods;
	}

	/**
	 * Yields the fields of the class, where those of the specification are
	 * added.
	 *
	 * @return the fields
	 */
	public List<Field> getFields() {
		return fields;
	}

	/**
	 * Adds the unit of this class, with its methods and fields, to the given
	 * program.
	 *
	 * @param program the program
	 *
	 * @return the unit
	 */
	public ClassUnit toLiSAUnit(Program program) {
		// the methods of a primitive type cannot be overridden
		ClassUnit unit = new ClassUnit(location, program, name, true);
		program.addUnit(unit);
		for (Method method : methods) {
			NativeCFG construct = method.toLiSACfg(unit);
			if (method.isInstance())
				unit.addInstanceCodeMember(construct);
			else
				unit.addCodeMember(construct);
		}
		for (Field field : fields) {
			Global global = field.toLiSAObject(unit);
			if (global.isInstance())
				unit.addInstanceGlobal(global);
			else
				unit.addGlobal(global);
		}
		return unit;
	}

	@Override
	public String toString() {
		return "class " + name;
	}
}
