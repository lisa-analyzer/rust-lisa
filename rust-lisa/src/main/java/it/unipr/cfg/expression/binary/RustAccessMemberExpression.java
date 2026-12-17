package it.unipr.cfg.expression.binary;

import it.unive.lisa.analysis.AbstractDomain;
import it.unive.lisa.analysis.AbstractLattice;
import it.unive.lisa.analysis.Analysis;
import it.unive.lisa.analysis.AnalysisState;
import it.unive.lisa.analysis.SemanticException;
import it.unive.lisa.analysis.StatementStore;
import it.unive.lisa.interprocedural.InterproceduralAnalysis;
import it.unive.lisa.program.Global;
import it.unive.lisa.program.cfg.CFG;
import it.unive.lisa.program.cfg.CodeLocation;
import it.unive.lisa.program.cfg.statement.BinaryExpression;
import it.unive.lisa.program.cfg.statement.Expression;
import it.unive.lisa.program.cfg.statement.Statement;
import it.unive.lisa.symbolic.SymbolicExpression;
import it.unive.lisa.symbolic.heap.AccessChild;
import it.unive.lisa.symbolic.heap.HeapDereference;
import it.unive.lisa.type.Type;

/**
 * Rust access to member expression (e.g., x.y).
 * 
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustAccessMemberExpression extends BinaryExpression {

	/**
	 * Builds the access to member expression.
	 * 
	 * @param cfg      the {@link CFG} where this expression lies
	 * @param location the location where this expression is defined
	 * @param left     the left-hand side of this expression
	 * @param right    the right-hand side of this expression
	 */
	public RustAccessMemberExpression(CFG cfg, CodeLocation location, Expression left, Expression right) {
		super(cfg, location, ".", right.getStaticType(), left, right);
	}

	@Override
	public String toString() {
		return getSubExpressions()[0] + "." + getSubExpressions()[1];
	}

	@Override
	public <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> fwdBinarySemantics(
			InterproceduralAnalysis<A, D> interprocedural,
			AnalysisState<A> state,
			SymbolicExpression left,
			SymbolicExpression right,
			StatementStore<A> expressions)
			throws SemanticException {
		Analysis<A, D> analysis = interprocedural.getAnalysis();
		AnalysisState<A> result = state.bottomExecution();

		// as for objects in LiSA, a struct is reached through a reference to
		// its memory location: the field is a child of the dereferenced value
		for (Type runtimeType : analysis.getRuntimeTypesOf(state, left, this)) {
			if (!runtimeType.isPointerType())
				continue;

			Type structType = runtimeType.asPointerType().getInnerType();
			// field-insensitive heaps merge a struct with its fields, so
			// references to the types of the fields can show up here too
			if (!structType.isUnitType())
				continue;

			Type accessChildType = getStaticType();
			if (accessChildType.isUntyped()) {
				// check whether we can do better than assigning Untyped to
				// the expression
				Global g = structType.asUnitType().getUnit().getInstanceGlobal(right.toString(), true);
				if (g != null)
					accessChildType = g.getStaticType();
			}

			HeapDereference container = new HeapDereference(structType, left, getLocation());
			AccessChild accessChild = new AccessChild(accessChildType, container, right, getLocation());
			result = result.lub(analysis.smallStepSemantics(state, accessChild, this));
		}

		return result;
	}

	@Override
	protected int compareSameClassAndParams(Statement o) {
		return 0; // no extra fields to compare
	}
}
