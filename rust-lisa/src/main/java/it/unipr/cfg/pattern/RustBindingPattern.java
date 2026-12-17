package it.unipr.cfg.pattern;

import it.unipr.cfg.expression.RustVariableRef;
import it.unipr.cfg.program.cfg.RustCFG;
import it.unipr.cfg.statement.assignment.RustLetAssignment;
import it.unipr.cfg.type.composite.RustReferenceType;
import it.unive.lisa.analysis.AbstractDomain;
import it.unive.lisa.analysis.AbstractLattice;
import it.unive.lisa.analysis.Analysis;
import it.unive.lisa.analysis.AnalysisState;
import it.unive.lisa.analysis.SemanticException;
import it.unive.lisa.lattices.heap.allocations.AllocationSite;
import it.unive.lisa.program.cfg.CFG;
import it.unive.lisa.program.cfg.CodeLocation;
import it.unive.lisa.program.cfg.ProgramPoint;
import it.unive.lisa.symbolic.SymbolicExpression;
import it.unive.lisa.symbolic.heap.AccessChild;
import it.unive.lisa.symbolic.heap.HeapDereference;
import it.unive.lisa.symbolic.heap.HeapReference;
import it.unive.lisa.symbolic.value.MemoryPointer;
import it.unive.lisa.symbolic.value.Variable;
import it.unive.lisa.type.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * A pattern made of an identifier (e.g., {@code x}, {@code mut x},
 * {@code ref x} or {@code x @ 1}), binding the variable to the matched value
 * (or to a reference to it, for {@code ref}) if the value matches the
 * sub-pattern after {@code @}, if any.
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 */
public class RustBindingPattern extends RustPattern {

	private final String name;

	private final boolean mutable;

	private final boolean byReference;

	private final RustPattern subPattern;

	/**
	 * Builds the pattern.
	 *
	 * @param location    the location of the pattern
	 * @param name        the name of the variable
	 * @param mutable     whether the pattern is marked with {@code mut} (i.e.,
	 *                        the variable is mutable, or the reference is
	 *                        mutable for {@code ref mut})
	 * @param byReference whether the variable is bound to a reference to the
	 *                        matched value ({@code ref})
	 * @param subPattern  the pattern after {@code @}, or {@code null}
	 */
	public RustBindingPattern(CodeLocation location, String name, boolean mutable, boolean byReference,
			RustPattern subPattern) {
		super(location);
		this.name = name;
		this.mutable = mutable;
		this.byReference = byReference;
		this.subPattern = subPattern;
	}

	/**
	 * Yields the name of the variable bound by this pattern.
	 *
	 * @return the name of the variable
	 */
	public String getName() {
		return name;
	}

	/**
	 * Yields whether the pattern is marked with {@code mut}.
	 *
	 * @return whether the pattern is marked with {@code mut}
	 */
	public boolean isMutable() {
		return mutable;
	}

	/**
	 * Yields whether this pattern is just a variable, that is, it does not bind
	 * it by reference and has no sub-pattern.
	 *
	 * @return whether this pattern is just a variable
	 */
	public boolean isVariable() {
		return !byReference && subPattern == null;
	}

	@Override
	public <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> match(
			AnalysisState<A> state,
			SymbolicExpression value,
			Analysis<A, D> analysis,
			ProgramPoint pp)
			throws SemanticException {
		AnalysisState<A> bound = state.bottomExecution();
		for (SymbolicExpression v : bindable(state, value, analysis, pp))
			bound = bound.lub(bind(state, v, analysis, pp));

		if (subPattern == null)
			return analysis.smallStepSemantics(bound, always(pp.getLocation()), pp);
		return subPattern.match(bound, value, analysis, pp);
	}

	private <A extends AbstractLattice<A>, D extends AbstractDomain<A>> List<SymbolicExpression> bindable(
			AnalysisState<A> state,
			SymbolicExpression value,
			Analysis<A, D> analysis,
			ProgramPoint pp)
			throws SemanticException {
		if (!byReference)
			return List.of(value);

		// as in RustRefExpression
		CodeLocation location = pp.getLocation();
		List<SymbolicExpression> result = new ArrayList<>();
		for (Type type : analysis.getRuntimeTypesOf(state, value, pp)) {
			RustReferenceType refType = new RustReferenceType(type, mutable);
			if (value instanceof AllocationSite)
				result.add(new MemoryPointer(refType, (AllocationSite) value, location));
			else if (value instanceof AccessChild || value instanceof HeapDereference)
				result.add(new HeapReference(refType, value, location));
			else
				// TODO the value is not stored in memory (e.g., a variable
				// that is never borrowed): the variable is bound to the value
				result.add(value);
		}
		return result;
	}

	private <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> bind(
			AnalysisState<A> state,
			SymbolicExpression value,
			Analysis<A, D> analysis,
			ProgramPoint pp)
			throws SemanticException {
		CFG cfg = pp.getCFG();
		CodeLocation location = pp.getLocation();
		if (!(cfg instanceof RustCFG && ((RustCFG) cfg).isBorrowed(name)))
			return analysis.assign(state, new Variable(value.getStaticType(), name, location), value, pp);

		// the variable is stored in its memory cell, as in a let
		AllocationSite cell = RustVariableRef.cellOf(cfg, name, value.getStaticType(), location);
		AnalysisState<A> cellState = analysis.smallStepSemantics(state, cell, pp);
		AnalysisState<A> result = state.bottomExecution();
		for (SymbolicExpression target : cellState.getExecutionExpressions()) {
			AnalysisState<A> assigned = analysis.assign(cellState, target, value, pp);
			if (target instanceof AllocationSite)
				assigned = RustLetAssignment.rootCell(analysis, assigned, (AllocationSite) target, name, location, pp);
			result = result.lub(assigned);
		}
		return result;
	}

	@Override
	public boolean isIrrefutable() {
		return subPattern == null || subPattern.isIrrefutable();
	}

	@Override
	public List<RustPattern> getSubPatterns() {
		return subPattern == null ? List.of() : List.of(subPattern);
	}

	@Override
	public Set<String> getBindings() {
		Set<String> result = new TreeSet<>(super.getBindings());
		result.add(name);
		return result;
	}

	@Override
	public String toString() {
		return (byReference ? "ref " : "") + (mutable ? "mut " : "") + name
				+ (subPattern == null ? "" : " @ " + subPattern);
	}
}
