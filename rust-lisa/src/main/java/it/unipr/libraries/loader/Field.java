package it.unipr.libraries.loader;

import it.unive.lisa.program.ConstantGlobal;
import it.unive.lisa.program.Global;
import it.unive.lisa.program.Unit;
import it.unive.lisa.program.cfg.CodeLocation;
import it.unive.lisa.symbolic.value.Constant;

/**
 * A field (or a constant) of a library specification. A constant with a value
 * (e.g., {@code MAX} of {@code i32}, with {@code default 2147483647}) is read
 * as its value, as the constants of the crate initialized by a literal are; one
 * with no value is an unknown value.
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 */
public class Field {

	private final CodeLocation location;

	private final boolean instance;

	private final String name;

	private final Type type;

	private final Object value;

	/**
	 * Builds the field.
	 *
	 * @param location the location of the field in the specification
	 * @param instance whether the field is an instance field
	 * @param name     the name of the field
	 * @param type     the type of the field
	 * @param value    the value of the constant (an {@link Integer}, a
	 *                     {@link Long} or a {@link java.math.BigInteger}, the
	 *                     smallest that holds it, or a {@link Boolean}), or
	 *                     {@code null} if it has none
	 */
	public Field(CodeLocation location, boolean instance, String name, Type type, Object value) {
		this.location = location;
		this.instance = instance;
		this.name = name;
		this.type = type;
		this.value = value;
	}

	/**
	 * Yields the global of this field, in the given unit.
	 *
	 * @param container the unit of the field
	 *
	 * @return the global, a {@link ConstantGlobal} if the field has a value
	 */
	public Global toLiSAObject(Unit container) {
		if (value != null)
			return new ConstantGlobal(location, container, name, new Constant(type.toLiSAType(), value, location));
		return new Global(location, container, name, instance, type.toLiSAType());
	}

	@Override
	public String toString() {
		return (instance ? "instance " : "") + name + ": " + type + (value == null ? "" : " = " + value);
	}
}
