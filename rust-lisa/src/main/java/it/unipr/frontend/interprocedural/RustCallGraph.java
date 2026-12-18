package it.unipr.frontend.interprocedural;

import it.unipr.cfg.type.primitive.RustPointerType;
import it.unive.lisa.interprocedural.callgraph.RTACallGraph;
import it.unive.lisa.program.CompilationUnit;
import it.unive.lisa.type.Type;

/**
 * The call graph for Rust: a Rapid Type Analysis one, where the receiver of a
 * method call is dereferenced automatically, as Rust does. A struct value is
 * reached through a pointer to its memory location, and a reference to it
 * (e.g., {@code self} in {@code self.m()}, or a parameter {@code p: &T} in
 * {@code p.m()}) through a pointer to that pointer: the methods of the receiver
 * are the ones of the struct (or enum) reached by following the references. Raw
 * pointers are not dereferenced automatically.
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 */
public class RustCallGraph extends RTACallGraph {

	/**
	 * Builds the call graph.
	 */
	public RustCallGraph() {
		super();
	}

	@Override
	public CompilationUnit getReceiverCompilationUnit(Type receiverType) {
		Type type = receiverType;
		while (type.isPointerType() && !(type instanceof RustPointerType))
			type = type.asPointerType().getInnerType();
		return type.isUnitType() ? type.asUnitType().getUnit() : null;
	}
}
