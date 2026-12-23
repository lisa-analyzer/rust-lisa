package it.unipr.libraries.loader;

import it.unipr.libraries.LibrarySpecificationParser.LibraryCreationException;
import java.lang.reflect.Field;

/**
 * A type written in a library specification as the public static field of a
 * class holding it (e.g.,
 * {@code type it.unipr.cfg.type.numeric.integer.signed.RustI32Type::INSTANCE}).
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 */
public class LiSAType implements Type {

	private final String name;

	private final String field;

	/**
	 * Builds the type.
	 *
	 * @param name  the full name of the class holding the type
	 * @param field the name of the field holding the type
	 */
	public LiSAType(String name, String field) {
		this.name = name;
		this.field = field;
	}

	@Override
	public it.unive.lisa.type.Type toLiSAType() {
		try {
			Field holder = Class.forName(name).getField(field);
			return (it.unive.lisa.type.Type) holder.get(null);
		} catch (ClassNotFoundException | NoSuchFieldException | SecurityException | IllegalArgumentException
				| IllegalAccessException | ClassCastException e) {
			throw new LibraryCreationException(e);
		}
	}

	@Override
	public String toString() {
		return name + "::" + field;
	}
}
