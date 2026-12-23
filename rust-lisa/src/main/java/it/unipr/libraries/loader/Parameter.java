package it.unipr.libraries.loader;

import it.unive.lisa.program.cfg.CodeLocation;

/**
 * A parameter of a method of a library specification.
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 */
public class Parameter {

	private final CodeLocation location;

	private final String name;

	private final Type type;

	/**
	 * Builds the parameter.
	 *
	 * @param location the location of the parameter in the specification
	 * @param name     the name of the parameter
	 * @param type     the type of the parameter
	 */
	public Parameter(CodeLocation location, String name, Type type) {
		this.location = location;
		this.name = name;
		this.type = type;
	}

	/**
	 * Yields the LiSA parameter corresponding to this parameter.
	 *
	 * @return the LiSA parameter
	 */
	public it.unive.lisa.program.cfg.Parameter toLiSAParameter() {
		return new it.unive.lisa.program.cfg.Parameter(location, name, type.toLiSAType());
	}

	@Override
	public String toString() {
		return name + ": " + type;
	}
}
