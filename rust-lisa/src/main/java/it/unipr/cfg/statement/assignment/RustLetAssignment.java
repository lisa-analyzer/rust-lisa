package it.unipr.cfg.statement.assignment;

import it.unipr.cfg.RustTyper;
import it.unipr.cfg.expression.RustVariableRef;
import it.unipr.cfg.type.composite.RustReferenceType;
import it.unipr.cfg.type.primitive.RustType;
import it.unipr.cfg.type.primitive.RustUnitType;
import it.unive.lisa.analysis.AbstractDomain;
import it.unive.lisa.analysis.AbstractLattice;
import it.unive.lisa.analysis.Analysis;
import it.unive.lisa.analysis.AnalysisState;
import it.unive.lisa.analysis.SemanticException;
import it.unive.lisa.analysis.StatementStore;
import it.unive.lisa.interprocedural.InterproceduralAnalysis;
import it.unive.lisa.lattices.heap.allocations.AllocationSite;
import it.unive.lisa.program.cfg.CFG;
import it.unive.lisa.program.cfg.CodeLocation;
import it.unive.lisa.program.cfg.ProgramPoint;
import it.unive.lisa.program.cfg.statement.BinaryExpression;
import it.unive.lisa.program.cfg.statement.Expression;
import it.unive.lisa.program.cfg.statement.Statement;
import it.unive.lisa.symbolic.SymbolicExpression;
import it.unive.lisa.symbolic.value.MemoryPointer;
import it.unive.lisa.symbolic.value.Variable;
import it.unive.lisa.type.ReferenceType;

/**
 * Rust assignment expression (e.g., let x = y).
 * 
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustLetAssignment extends BinaryExpression {

	/**
	 * Builds the let assignment expression.
	 * 
	 * @param cfg      the {@link CFG} where this expression lies
	 * @param location the location where this expression is defined
	 * @param left     the left-hand side of this expression
	 * @param right    the right-hand side of this expression
	 */
	public RustLetAssignment(CFG cfg, CodeLocation location, Expression left, Expression right) {
		super(cfg, location, "=", RustUnitType.getInstance(), left, right);
	}

	@Override
	public String toString() {
		return "let " + getLeft().toString() + " : " + getLeft().getStaticType().toString() + " = " + getRight();
	}

	/**
	 * Implements ownership: after the assignment, the right-hand side is
	 * forgotten if it is a variable that has been moved, that is, if it is not
	 * a Rust reference and none of its types can be copied.
	 */
	private <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> checkOwnership(
			AnalysisState<A> state,
			AnalysisState<A> assigned,
			SymbolicExpression right,
			Analysis<A, D> analysis)
			throws SemanticException {
		if (!(right.getStaticType() instanceof RustReferenceType) && right instanceof Variable) {
			boolean noneCopiable = analysis.getRuntimeTypesOf(state, right, this).stream()
					.map(t -> t instanceof ReferenceType && !(t instanceof RustReferenceType)
							? ((ReferenceType) t).getInnerType()
							: t)
					.allMatch(t -> t instanceof RustType && !((RustType) t).isCopiable());

			if (noneCopiable)
				return assigned.forgetIdentifier((Variable) right, this);
		}

		return assigned;
	}

	@Override
	public <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> fwdBinarySemantics(
			InterproceduralAnalysis<A, D> interprocedural,
			AnalysisState<A> state,
			SymbolicExpression left,
			SymbolicExpression right,
			StatementStore<A> statementStore)
			throws SemanticException {
		Analysis<A, D> analysis = interprocedural.getAnalysis();

		// a literal without a suffix has the declared type (e.g., 2.5 in let
		// x: f32 = 2.5;)
		right = RustTyper.typeLiterals(right, getLeft().getStaticType());
		AnalysisState<A> assigned = analysis.assign(state, left, right, this);
		if (left instanceof AllocationSite && getLeft() instanceof RustVariableRef) {
			String name = ((RustVariableRef) getLeft()).getName();
			if (right instanceof Variable && ((Variable) right).getName().equals(name))
				// a parameter stored in its own cell (see
				// RustCodeMemberVisitor): it is not moved, and from now on it
				// points to the cell instead of holding the value
				return rootCell(analysis, assigned.forgetIdentifier((Variable) right, this), (AllocationSite) left,
						name, getLocation(), this);
			assigned = rootCell(analysis, assigned, (AllocationSite) left, name, getLocation(), this);
		}

		return checkOwnership(state, assigned, right, analysis);
	}

	/**
	 * Makes a variable stored in a memory cell (see {@link RustVariableRef})
	 * point to its cell, so that the cell is not garbage collected while the
	 * variable exists. This is done only once, as reassigning the pointer would
	 * collect the cell.
	 * 
	 * @param <A>      the kind of {@link AbstractLattice} produced by the
	 *                     domain {@code D}
	 * @param <D>      the kind of {@link AbstractDomain} to run during the
	 *                     analysis
	 * @param analysis the analysis
	 * @param state    the state where the cell has been assigned
	 * @param cell     the cell of the variable
	 * @param name     the name of the variable
	 * @param location the location of the assignment
	 * @param pp       the program point of the assignment
	 * 
	 * @return the state where the variable points to its cell, with the
	 *             execution expressions of {@code state}
	 * 
	 * @throws SemanticException if something goes wrong during the computation
	 */
	public static <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> rootCell(
			Analysis<A, D> analysis, AnalysisState<A> state, AllocationSite cell, String name, CodeLocation location,
			ProgramPoint pp)
			throws SemanticException {
		ReferenceType type = new ReferenceType(cell.getStaticType());
		Variable variable = new Variable(type, name, location);
		if (state.knowsIdentifier(variable))
			return state;
		MemoryPointer pointer = new MemoryPointer(type, cell, location);
		return analysis.assign(state, variable, pointer, pp).withExecutionExpressions(state.getExecutionExpressions());
	}

	@Override
	protected int compareSameClassAndParams(Statement o) {
		return 0; // no extra fields to compare
	}
}
