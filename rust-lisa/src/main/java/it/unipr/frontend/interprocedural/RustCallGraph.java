package it.unipr.frontend.interprocedural;

import it.unipr.cfg.type.primitive.RustPointerType;
import it.unive.lisa.analysis.symbols.SymbolAliasing;
import it.unive.lisa.interprocedural.callgraph.CallResolutionException;
import it.unive.lisa.interprocedural.callgraph.RTACallGraph;
import it.unive.lisa.program.CompilationUnit;
import it.unive.lisa.program.cfg.CFG;
import it.unive.lisa.program.cfg.NativeCFG;
import it.unive.lisa.program.cfg.statement.call.UnresolvedCall;
import it.unive.lisa.type.Type;
import java.util.Collection;
import java.util.Set;

/**
 * The call graph for Rust: a Rapid Type Analysis one, where the receiver of a
 * method call is dereferenced automatically, as Rust does. A struct value is
 * reached through a pointer to its memory location, and a reference to it
 * (e.g., {@code self} in {@code self.m()}, or a parameter {@code p: &T} in
 * {@code p.m()}) through a pointer to that pointer: the methods of the receiver
 * are the ones of the struct (or enum) reached by following the references. Raw
 * pointers are not dereferenced automatically. A call qualified by a module or
 * a type outside the crate (e.g., {@code std::mem::swap(&mut a, &mut b)} or
 * {@code i32::abs(x)}) has no targets: it is a call to code that is not in the
 * program.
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
	public void resolveNonInstance(
			UnresolvedCall call,
			Set<Type>[] types,
			Collection<CFG> targets,
			Collection<NativeCFG> natives,
			SymbolAliasing aliasing)
			throws CallResolutionException {
		if (call.getQualifier() != null && call.getProgram().getUnit(call.getQualifier()) == null
				&& !call.getQualifier().equals(call.getProgram().getName()))
			// a module or a type outside the crate
			return;
		super.resolveNonInstance(call, types, targets, natives, aliasing);
	}

	@Override
	public CompilationUnit getReceiverCompilationUnit(Type receiverType) {
		Type type = receiverType;
		while (type.isPointerType() && !(type instanceof RustPointerType))
			type = type.asPointerType().getInnerType();
		return type.isUnitType() ? type.asUnitType().getUnit() : null;
	}
}
