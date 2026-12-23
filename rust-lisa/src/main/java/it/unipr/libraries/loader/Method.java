package it.unipr.libraries.loader;

import it.unipr.libraries.LibrarySpecificationParser.LibraryCreationException;
import it.unive.lisa.program.Unit;
import it.unive.lisa.program.cfg.CFG;
import it.unive.lisa.program.cfg.CodeLocation;
import it.unive.lisa.program.cfg.CodeMemberDescriptor;
import it.unive.lisa.program.cfg.NativeCFG;
import it.unive.lisa.program.cfg.statement.Expression;
import it.unive.lisa.program.cfg.statement.NaryExpression;
import java.util.ArrayList;
import java.util.List;

/**
 * A method (or a function) of a library specification, whose semantics is the
 * one of the construct implementing it (e.g.,
 * {@code it.unipr.libraries.cmp.Max} for {@code std::cmp::max}).
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 */
public class Method {

	private final CodeLocation location;

	private final boolean instance;

	private final boolean sealed;

	private final String name;

	private final String implementation;

	private final Type type;

	private final List<Parameter> params = new ArrayList<>();

	/**
	 * Builds the method.
	 *
	 * @param location       the location of the method in the specification
	 * @param instance       whether the method is an instance method (e.g.,
	 *                           {@code abs} of {@code i32}, called as
	 *                           {@code x.abs()})
	 * @param sealed         whether the method cannot be overridden
	 * @param name           the name of the method
	 * @param implementation the full name of the class of the construct
	 *                           implementing the method
	 * @param type           the return type of the method
	 */
	public Method(CodeLocation location, boolean instance, boolean sealed, String name, String implementation,
			Type type) {
		this.location = location;
		this.instance = instance;
		this.sealed = sealed;
		this.name = name;
		this.implementation = implementation;
		this.type = type;
	}

	/**
	 * Yields the name of the method.
	 *
	 * @return the name
	 */
	public String getName() {
		return name;
	}

	/**
	 * Yields whether the method is an instance method.
	 *
	 * @return whether the method is an instance method
	 */
	public boolean isInstance() {
		return instance;
	}

	/**
	 * Yields the parameters of the method, where those of the specification are
	 * added.
	 *
	 * @return the parameters
	 */
	public List<Parameter> getParams() {
		return params;
	}

	/**
	 * Yields the native cfg of this method, in the given unit.
	 *
	 * @param container the unit of the method
	 *
	 * @return the native cfg
	 *
	 * @throws LibraryCreationException if the class of the implementing
	 *                                      construct is not found, or it is not
	 *                                      a construct with a {@code build}
	 *                                      method
	 */
	@SuppressWarnings("unchecked")
	public NativeCFG toLiSACfg(Unit container) {
		it.unive.lisa.program.cfg.Parameter[] formals = new it.unive.lisa.program.cfg.Parameter[params.size()];
		for (int i = 0; i < formals.length; i++)
			formals[i] = params.get(i).toLiSAParameter();

		CodeMemberDescriptor descriptor = new CodeMemberDescriptor(location, container, instance, name,
				type.toLiSAType(), formals);
		descriptor.setOverridable(!sealed);
		try {
			Class<?> construct = Class.forName(implementation);
			if (!NaryExpression.class.isAssignableFrom(construct))
				throw new LibraryCreationException(implementation + " is not an expression");
			// the method building the construct for a call (see
			// NativeCFG#rewrite)
			construct.getDeclaredMethod("build", CFG.class, CodeLocation.class, Expression[].class);
			return new NativeCFG(descriptor, (Class<? extends NaryExpression>) construct);
		} catch (ClassNotFoundException | NoSuchMethodException | SecurityException | IllegalArgumentException e) {
			throw new LibraryCreationException(e);
		}
	}

	@Override
	public String toString() {
		return (instance ? "instance " : "") + name + params + " -> " + type + ": " + implementation;
	}
}
