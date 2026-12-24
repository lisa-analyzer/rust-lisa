package it.unipr.frontend.interprocedural;

import it.unipr.cfg.type.composite.RustRangeType;
import it.unipr.cfg.type.numeric.floating.RustF64Type;
import it.unipr.cfg.type.numeric.floating.RustUnconstrainedFloat;
import it.unipr.cfg.type.numeric.integer.RustUnconstrainedInt;
import it.unipr.cfg.type.numeric.integer.signed.RustI32Type;
import it.unipr.cfg.type.primitive.RustPointerType;
import it.unipr.cfg.type.primitive.RustType;
import it.unipr.libraries.LibrarySpecificationProvider;
import it.unive.lisa.analysis.symbols.SymbolAliasing;
import it.unive.lisa.events.EventQueue;
import it.unive.lisa.interprocedural.callgraph.CallGraphConstructionException;
import it.unive.lisa.interprocedural.callgraph.CallResolutionException;
import it.unive.lisa.interprocedural.callgraph.RTACallGraph;
import it.unive.lisa.program.Application;
import it.unive.lisa.program.ClassUnit;
import it.unive.lisa.program.CompilationUnit;
import it.unive.lisa.program.Program;
import it.unive.lisa.program.cfg.CFG;
import it.unive.lisa.program.cfg.NativeCFG;
import it.unive.lisa.program.cfg.statement.call.Call;
import it.unive.lisa.program.cfg.statement.call.Call.CallType;
import it.unive.lisa.program.cfg.statement.call.MultiCall;
import it.unive.lisa.program.cfg.statement.call.OpenCall;
import it.unive.lisa.program.cfg.statement.call.UnresolvedCall;
import it.unive.lisa.type.Type;
import java.util.ArrayList;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The call graph for Rust: a Rapid Type Analysis one, where the receiver of a
 * method call is dereferenced automatically, as Rust does. A struct value is
 * reached through a pointer to its memory location, and a reference to it
 * (e.g., {@code self} in {@code self.m()}, or a parameter {@code p: &T} in
 * {@code p.m()}) through a pointer to that pointer: the methods of the receiver
 * are the ones of the struct (or enum) reached by following the references. Raw
 * pointers are not dereferenced automatically. A call qualified by a module or
 * a type outside the crate (e.g., {@code std::mem::swap(&mut a, &mut b)}) has
 * no targets, unless a library models the function (e.g.,
 * {@code std::cmp::max(a, b)}, or {@code i32::abs(x)}): it is a call to code
 * that is not in the program. A method call whose receiver might be a value of
 * a type without such a method in the program (e.g., {@code v.len()}, with
 * {@code v} a {@code Vec} or an unknown value) is also a call to code that is
 * not in the program, besides a call to the methods of the program it is
 * resolved to.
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

	/**
	 * The resolved calls that are also calls to code that is not in the
	 * program, for each call resolved by LiSA (that caches them).
	 */
	private final Map<Call, Call> withOpenCalls = new IdentityHashMap<>();

	/**
	 * The application whose calls are resolved.
	 */
	private Application app;

	@Override
	public void init(Application app, EventQueue events) throws CallGraphConstructionException {
		super.init(app, events);
		this.app = app;
		withOpenCalls.clear();
	}

	/**
	 * {@inheritDoc}<br>
	 * <br>
	 * A method call resolved to the methods of some types of its receiver
	 * (e.g., {@code v.len()}, with {@code v} an unknown value, to the
	 * {@code len} method of a struct of the program) is also an open call if
	 * one of the other types has no such method in the program (e.g., a
	 * {@code Vec}, whose {@code len} is outside the crate, or a struct deriving
	 * the method): its result is the lub of the ones of the methods and of the
	 * open call.
	 */
	@Override
	public Call resolve(UnresolvedCall call, Set<Type>[] types, SymbolAliasing aliasing)
			throws CallResolutionException {
		Call resolved = super.resolve(call, types, aliasing);
		if (call.getCallType() != CallType.INSTANCE || resolved instanceof OpenCall)
			return resolved;

		Call cached = withOpenCalls.get(resolved);
		if (cached != null)
			return cached;

		Call result = resolved;
		if (hasTypeWithoutTargets(call, types, aliasing)) {
			result = new MultiCall(call, resolved, new OpenCall(call));
			result.setSource(call);
		}
		withOpenCalls.put(resolved, result);
		return result;
	}

	/**
	 * Yields whether one of the possible types of the receiver of the given
	 * method call has no method of the program that the call is resolved to.
	 */
	private boolean hasTypeWithoutTargets(UnresolvedCall call, Set<Type>[] types, SymbolAliasing aliasing)
			throws CallResolutionException {
		// a parameter of unknown runtime types might be of any type
		// compatible with its static one, as for LiSA's resolution
		Set<Type>[] known = types.clone();
		for (int i = 0; i < known.length; i++)
			if (known[i] == null || known[i].isEmpty())
				known[i] = call.getParameters()[i].getStaticType().allInstances(call.getProgram().getTypes());

		for (Type type : getPossibleTypesOfReceiver(call.getParameters()[0], known[0])) {
			Set<Type>[] single = known.clone();
			single[0] = Set.of(type);
			List<CFG> targets = new ArrayList<>();
			List<NativeCFG> natives = new ArrayList<>();
			resolveInstance(call, single, targets, natives, aliasing);
			if (targets.isEmpty() && natives.isEmpty())
				return true;
		}
		return false;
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
			// a module or a type outside the crate, or no unit at all (the
			// empty qualifier of a function the crate does not declare)
			return;
		super.resolveNonInstance(call, types, targets, natives, aliasing);
	}

	/**
	 * {@inheritDoc}<br>
	 * <br>
	 * The methods of a value of a primitive type (e.g., {@code abs} in
	 * {@code x.abs()}) are the ones of the class named after the type, modeled
	 * by a library (see
	 * {@link it.unipr.libraries.LibrarySpecificationProvider}). An integer
	 * (floating point) literal whose type is not inferred has the methods of
	 * {@code i32} ({@code f64}), as Rust does for the literals with no other
	 * constraint. The methods of a range (e.g., {@code rev} in
	 * {@code (0..10).rev()}) are the ones of the class named after the type of
	 * the range (e.g., {@code Range}), modeled by a library, and not the ones
	 * of a struct of the crate with that name.
	 */
	@Override
	public CompilationUnit getReceiverCompilationUnit(Type receiverType) {
		Type type = receiverType;
		while (type.isPointerType() && !(type instanceof RustPointerType))
			type = type.asPointerType().getInnerType();
		if (type.isUnitType())
			return type.asUnitType().getUnit();
		if (type instanceof RustRangeType) {
			String name = ((RustRangeType) type).getKind().getName();
			if (LibrarySpecificationProvider.isImported(name))
				for (Program program : app.getPrograms())
					if (program.getUnit(name) instanceof ClassUnit)
						return (ClassUnit) program.getUnit(name);
			return null;
		}
		if (type instanceof RustUnconstrainedInt)
			type = RustI32Type.getInstance();
		else if (type instanceof RustUnconstrainedFloat)
			type = RustF64Type.getInstance();
		if (type instanceof RustType)
			for (Program program : app.getPrograms())
				if (program.getUnit(type.toString()) instanceof ClassUnit)
					return (ClassUnit) program.getUnit(type.toString());
		return null;
	}
}
