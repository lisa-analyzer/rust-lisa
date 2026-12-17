package it.unipr.frontend.visitor;

import static it.unipr.frontend.RustFrontendUtilities.getCol;
import static it.unipr.frontend.RustFrontendUtilities.getLine;
import static it.unipr.frontend.RustFrontendUtilities.locationOf;

import it.unipr.cfg.expression.RustVariableRef;
import it.unipr.cfg.expression.binary.RustAccessMemberExpression;
import it.unipr.cfg.expression.binary.RustArrayAccess;
import it.unipr.cfg.expression.binary.RustDestructuringExpression;
import it.unipr.cfg.expression.binary.RustRangeExpression;
import it.unipr.cfg.expression.binary.RustTupleAccess;
import it.unipr.cfg.expression.binary.bitwise.RustAndBitwiseExpression;
import it.unipr.cfg.expression.binary.bitwise.RustLeftShiftExpression;
import it.unipr.cfg.expression.binary.bitwise.RustOrBitwiseExpression;
import it.unipr.cfg.expression.binary.bitwise.RustRightShiftExpression;
import it.unipr.cfg.expression.binary.bitwise.RustXorBitwiseExpression;
import it.unipr.cfg.expression.binary.numeric.RustAddExpression;
import it.unipr.cfg.expression.binary.numeric.RustDivExpression;
import it.unipr.cfg.expression.binary.numeric.RustMinusExpression;
import it.unipr.cfg.expression.binary.numeric.RustModExpression;
import it.unipr.cfg.expression.binary.numeric.RustMulExpression;
import it.unipr.cfg.expression.binary.numeric.RustSubExpression;
import it.unipr.cfg.expression.comparison.RustAndExpression;
import it.unipr.cfg.expression.comparison.RustEqualExpression;
import it.unipr.cfg.expression.comparison.RustGreaterEqualExpression;
import it.unipr.cfg.expression.comparison.RustGreaterExpression;
import it.unipr.cfg.expression.comparison.RustLessEqualExpression;
import it.unipr.cfg.expression.comparison.RustLessExpression;
import it.unipr.cfg.expression.comparison.RustNotEqualExpression;
import it.unipr.cfg.expression.comparison.RustOrExpression;
import it.unipr.cfg.expression.literal.RustArrayLiteral;
import it.unipr.cfg.expression.literal.RustBoolean;
import it.unipr.cfg.expression.literal.RustChar;
import it.unipr.cfg.expression.literal.RustFloat;
import it.unipr.cfg.expression.literal.RustInteger;
import it.unipr.cfg.expression.literal.RustString;
import it.unipr.cfg.expression.literal.RustStructLiteral;
import it.unipr.cfg.expression.literal.RustTupleLiteral;
import it.unipr.cfg.expression.literal.RustUnitLiteral;
import it.unipr.cfg.expression.literal.enums.RustEnumLiteral;
import it.unipr.cfg.expression.literal.enums.RustEnumSimpleLiteral;
import it.unipr.cfg.expression.literal.enums.RustEnumStructLiteral;
import it.unipr.cfg.expression.literal.enums.RustEnumTupleLiteral;
import it.unipr.cfg.expression.unary.RustBoxExpression;
import it.unipr.cfg.expression.unary.RustCastExpression;
import it.unipr.cfg.expression.unary.RustDerefExpression;
import it.unipr.cfg.expression.unary.RustDoubleRefExpression;
import it.unipr.cfg.expression.unary.RustNotExpression;
import it.unipr.cfg.expression.unary.RustRangeFromExpression;
import it.unipr.cfg.expression.unary.RustRefExpression;
import it.unipr.cfg.program.cfg.RustCFG;
import it.unipr.cfg.program.cfg.RustCodeMememberDescriptor;
import it.unipr.cfg.program.cfg.RustParameter;
import it.unipr.cfg.program.unit.RustEnumUnit;
import it.unipr.cfg.program.unit.RustTraitUnit;
import it.unipr.cfg.statement.assignment.RustAssignment;
import it.unipr.cfg.statement.assignment.RustLetAssignment;
import it.unipr.cfg.statement.controlflow.RustBreak;
import it.unipr.cfg.statement.controlflow.RustContinue;
import it.unipr.cfg.statement.unsafe.RustUnsafeEnterStatement;
import it.unipr.cfg.statement.unsafe.RustUnsafeExitStatement;
import it.unipr.cfg.type.composite.RustArrayType;
import it.unipr.cfg.type.composite.RustForeignType;
import it.unipr.cfg.type.composite.RustReferenceType;
import it.unipr.cfg.type.composite.RustStructType;
import it.unipr.cfg.type.composite.RustTraitType;
import it.unipr.cfg.type.composite.enums.RustEnumType;
import it.unipr.cfg.type.primitive.RustUnitType;
import it.unipr.cfg.utils.RustCFGFactory;
import it.unipr.cfg.utils.keeper.RustAccessResolverKeeper;
import it.unipr.cfg.utils.keeper.RustArrayAccessKeeper;
import it.unipr.cfg.utils.keeper.RustAttributeAccessKeeper;
import it.unipr.cfg.utils.keeper.RustFunctionCallKeeper;
import it.unipr.cfg.utils.keeper.RustFunctionDecoratorKeeper;
import it.unipr.cfg.utils.keeper.RustMatchAndKeeper;
import it.unipr.cfg.utils.keeper.RustMatchKeeper;
import it.unipr.cfg.utils.keeper.RustMatchOrKeeper;
import it.unipr.cfg.utils.keeper.RustMethodKeeper;
import it.unipr.cfg.utils.keeper.RustReturnKeeper;
import it.unipr.cfg.utils.keeper.RustTupleAccessKeeper;
import it.unipr.frontend.RustFrontend;
import it.unipr.rust.antlr.RustBaseVisitor;
import it.unipr.rust.antlr.RustLexer;
import it.unipr.rust.antlr.RustParser;
import it.unipr.rust.antlr.RustParser.*;
import it.unive.lisa.program.CompilationUnit;
import it.unive.lisa.program.Global;
import it.unive.lisa.program.Program;
import it.unive.lisa.program.SourceCodeLocation;
import it.unive.lisa.program.Unit;
import it.unive.lisa.program.cfg.AbstractCodeMember;
import it.unive.lisa.program.cfg.CFG;
import it.unive.lisa.program.cfg.CodeLocation;
import it.unive.lisa.program.cfg.CodeMember;
import it.unive.lisa.program.cfg.CodeMemberDescriptor;
import it.unive.lisa.program.cfg.Parameter;
import it.unive.lisa.program.cfg.edge.Edge;
import it.unive.lisa.program.cfg.edge.FalseEdge;
import it.unive.lisa.program.cfg.edge.SequentialEdge;
import it.unive.lisa.program.cfg.edge.TrueEdge;
import it.unive.lisa.program.cfg.statement.Expression;
import it.unive.lisa.program.cfg.statement.NaryExpression;
import it.unive.lisa.program.cfg.statement.NoOp;
import it.unive.lisa.program.cfg.statement.Statement;
import it.unive.lisa.program.cfg.statement.VariableRef;
import it.unive.lisa.program.cfg.statement.call.Call.CallType;
import it.unive.lisa.program.cfg.statement.call.UnresolvedCall;
import it.unive.lisa.program.cfg.statement.global.AccessGlobal;
import it.unive.lisa.program.cfg.statement.literal.NullLiteral;
import it.unive.lisa.type.ReferenceType;
import it.unive.lisa.type.Type;
import it.unive.lisa.type.Untyped;
import it.unive.lisa.util.frontend.ControlFlowTracker;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.tree.ParseTree;
import org.antlr.v4.runtime.tree.TerminalNode;
import org.apache.commons.lang3.tuple.Pair;
import org.apache.commons.lang3.tuple.Triple;

/**
 * Code member visitor for Rust.
 * 
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustCodeMemberVisitor extends RustBaseVisitor<Object> {

	/**
	 * File path of the Rust program to be analyzed.
	 */
	private final String filePath;

	/**
	 * Reference to the LiSA program that it is currently analyzed.
	 */
	private final Program program;

	/**
	 * Current compilation unit to which code members should be added.
	 */
	private final CompilationUnit unit;

	/**
	 * The number of iterators of {@code for} loops built so far, used to give
	 * each loop its own iterator variable
	 */
	private int iterators = 0;

	/**
	 * The {@code break}s and {@code continue}s found in the loops being built,
	 * the innermost loop on top
	 */
	private final Deque<ControlFlowTracker> loops = new LinkedList<>();

	/**
	 * Current control-flow graph to which code members should be added.
	 */
	private RustCFG currentCfg;

	/**
	 * Function use by {@link removeFrom} for collecting nodes to remove
	 * 
	 * @param nodesList a initially empty list of nodes
	 * @param edgesList a initially empty list of edges
	 * @param node      the node to be considered as root for removal
	 */
	private void visitNodes(List<Statement> nodesList, List<Edge> edgesList, Statement node) {
		currentCfg.getOutgoingEdges(node).stream().forEach(edge -> {
			edgesList.add(edge);
			nodesList.add(edge.getDestination());
			visitNodes(nodesList, edgesList, edge.getDestination());
		});
	}

	/**
	 * Removes every node and edge that is reachable from the given `root`
	 * 
	 * @param node the node to use as `root` for removal
	 */
	private void removeFrom(Statement node) {
		List<Statement> nodes = new ArrayList<Statement>();
		List<Edge> edges = new ArrayList<Edge>();
		visitNodes(nodes, edges, node);

		// getNodes() and getEdges() return copies: nodes and edges are removed
		// through the node list
		edges.forEach(e -> currentCfg.getNodeList().removeEdge(e));
		nodes.forEach(n -> currentCfg.getNodeList().removeNode(n));
		currentCfg.getNodeList().removeNode(node);
	}

	/**
	 * Builds a code member visitor for Rust.
	 * 
	 * @param filePath file path of the Rust program to be analyzed
	 * @param program  reference to the LiSA program that it is currently
	 *                     analyzed
	 * @param unit     current compilation unit to which code members should be
	 *                     added
	 */
	public RustCodeMemberVisitor(String filePath, Program program, CompilationUnit unit) {
		this.filePath = filePath;
		this.program = program;
		this.unit = unit;
	}

	/**
	 * Yields the current control flow graph.
	 * 
	 * @return the current cfg
	 */
	public CFG getCurrentCfg() {
		return currentCfg;
	}

	/**
	 * Yields the current compilation unit.
	 * 
	 * @return the current compilation unit
	 */
	public CompilationUnit getCompilationUnit() {
		return unit;
	}

	/**
	 * Yields the current file path.
	 * 
	 * @return the current file path
	 */
	public String getFilePath() {
		return filePath;
	}

	@Override
	public CFG visitFn_decl(Fn_declContext ctx) {
		RustCFGFactory factory = new RustCFGFactory();

		RustFunctionDecoratorKeeper decorators = visitFn_head(ctx.fn_head());
		factory.setDecorators(decorators);

		Type returnType = RustUnitType.getInstance();
		if (ctx.fn_rtype() != null)
			returnType = new RustTypeVisitor(filePath, unit, program).visitFn_rtype(ctx.fn_rtype());

		if (returnType.isInMemoryType())
			returnType = new ReferenceType(returnType);

		List<RustParameter> parameters = new ArrayList<>();
		if (ctx.param_list() != null)
			parameters = visitParam_list(ctx.param_list());
		Parameter[] parametersArray = parameters.toArray(new Parameter[0]);

		CodeMemberDescriptor cfgDesc = new CodeMemberDescriptor(locationOf(ctx, filePath), unit, false,
				decorators.getName(), returnType, parametersArray);
		factory.setDescriptor(cfgDesc);

		RustCFG rustCFG = factory.produce();
		currentCfg = rustCFG;
		collectBorrowedVariables(ctx.block_with_inner_attrs(), parametersArray);

		Pair<Statement, Statement> block = visitBlock_with_inner_attrs(ctx.block_with_inner_attrs());
		currentCfg.getEntrypoints().add(block.getLeft());

		rustCFG.finalize(ctx);

		if (cfgDesc.getName().equals("main"))
			program.getEntryPoints().add(rustCFG);

		return rustCFG;
	}

	@Override
	public Object visitVisibility(VisibilityContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitVisibility_restriction(Visibility_restrictionContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Expression visitItem_macro_use(Item_macro_useContext ctx) {
		Expression macroPath = visitItem_macro_path(ctx.item_macro_path());

		if (ctx.ident() != null)
			// TODO skipping for now because the ident here is used only in
			// macro definition and not in macro calls
			throw new UnsupportedOperationException("Ident " + ctx.ident().getText()
					+ " is used only in macro definition, which is a feature that is currently not supported");

		List<Expression> arguments = visitItem_macro_tail(ctx.item_macro_tail());

		return new UnresolvedCall(currentCfg, locationOf(ctx, filePath), CallType.STATIC, null,
				macroPath.toString() + "!", RustFrontend.EVALUATION_ORDER, callType(macroPath.toString() + "!"),
				arguments.toArray(new Expression[0]));
	}

	/**
	 * Registers in {@link #currentCfg} the local variables whose address is
	 * taken in the given body, that is, the variables {@code x} appearing in
	 * {@code &x}, {@code &mut x} or {@code &&x}. Parameters are not registered.
	 * 
	 * @param body    the body of the function
	 * @param formals the parameters of the function
	 */
	private void collectBorrowedVariables(ParseTree body, Parameter[] formals) {
		Set<String> names = new HashSet<>();
		for (Parameter formal : formals)
			names.add(formal.getName());

		Deque<ParseTree> ws = new LinkedList<>();
		ws.push(body);
		while (!ws.isEmpty()) {
			ParseTree tree = ws.pop();
			ParseTree operand = null;
			if (tree instanceof Pre_exprContext)
				operand = ((Pre_exprContext) tree).pre_expr();
			else if (tree instanceof Pre_expr_no_structContext)
				operand = ((Pre_expr_no_structContext) tree).pre_expr_no_struct();

			if (operand != null) {
				String operator = tree.getChild(0).getText();
				String name = operand.getText();
				if ((operator.equals("&") || operator.equals("&&"))
						&& name.matches("[A-Za-z_][A-Za-z0-9_]*") && !names.contains(name))
					currentCfg.addBorrowedVariable(name);
			}

			// the receiver of a method call is borrowed implicitly when the
			// method takes &self or &mut self
			ParseTree receiver = null;
			Post_expr_tailContext tail = null;
			if (tree instanceof Post_exprContext) {
				receiver = ((Post_exprContext) tree).post_expr();
				tail = ((Post_exprContext) tree).post_expr_tail();
			} else if (tree instanceof Post_expr_no_structContext) {
				receiver = ((Post_expr_no_structContext) tree).post_expr_no_struct();
				tail = ((Post_expr_no_structContext) tree).post_expr_tail();
			}

			if (receiver != null && tail != null && tail.ident() != null && tail.getChild(0).getText().equals(".")) {
				boolean call = false;
				for (int i = 0; i < tail.getChildCount(); i++)
					call |= tail.getChild(i).getText().equals("(");
				String name = receiver.getText();
				if (call && name.matches("[A-Za-z_][A-Za-z0-9_]*") && !names.contains(name))
					currentCfg.addBorrowedVariable(name);
			}

			for (int i = 0; i < tree.getChildCount(); i++)
				ws.push(tree.getChild(i));
		}
	}

	/**
	 * Yields the static type of a call to the given macro or unqualified
	 * function, used as the type of its result when the call cannot be resolved
	 * to a cfg: {@code println!} returns the unit type, and extern functions
	 * return their declared type. In all other cases, the type is unknown.
	 * 
	 * @param targetName the name of the macro (with the trailing {@code !}) or
	 *                       of the function
	 * 
	 * @return the static type of the call
	 */
	private Type callType(String targetName) {
		if (targetName.equals("println!"))
			return RustUnitType.getInstance();

		// extern blocks are visited before everything else, and their unit is
		// an ancestor of the unit of the file
		for (Unit u : program.getUnits())
			if (u instanceof CompilationUnit)
				for (CompilationUnit ancestor : ((CompilationUnit) u).getImmediateAncestors())
					if (ancestor.getName().equals("extern"))
						// there is no overloading in Rust
						for (CodeMember extern : ancestor.getCodeMembersByName(targetName))
							return extern.getDescriptor().getReturnType();

		return Untyped.INSTANCE;
	}

	@Override
	public Expression visitItem_macro_path(Item_macro_pathContext ctx) {
		if (ctx.item_macro_path_parent() != null) {
			Expression parent = visitItem_macro_path_parent(ctx.item_macro_path_parent());
			Expression child = new RustVariableRef(currentCfg, locationOf(ctx, filePath), ctx.ident().getText(), false);

			Global global = new Global(locationOf(ctx, filePath), program, child.toString(), true);
			// TODO check if the toString is enough or it needs something else
			Unit unit = program.getUnit(parent.toString());

			return new AccessGlobal(currentCfg, locationOf(ctx, filePath), unit, global);
		}

		return new RustVariableRef(currentCfg, locationOf(ctx, filePath), ctx.ident().getText(), false);
	}

	@Override
	public Expression visitItem_macro_path_parent(Item_macro_path_parentContext ctx) {
		if (ctx.getChild(0).getText().equals("self"))
			return new RustVariableRef(currentCfg, locationOf(ctx, filePath), "self", false);
		else if (ctx.item_macro_path_parent() == null)
			return visitItem_macro_path_segment(ctx.item_macro_path_segment());

		Expression child = visitItem_macro_path_segment(ctx.item_macro_path_segment());
		Expression parent = visitItem_macro_path_parent(ctx.item_macro_path_parent());

		Global global = new Global(locationOf(ctx, filePath), program, child.toString(), true);
		// TODO check if the toString is enough or it needs something else
		Unit unit = program.getUnit(parent.toString());

		return new AccessGlobal(currentCfg, locationOf(ctx, filePath), unit, global);
	}

	@Override
	public Expression visitItem_macro_path_segment(Item_macro_path_segmentContext ctx) {
		if (ctx.getText().equals("super"))
			return new RustVariableRef(currentCfg, locationOf(ctx, filePath), "super", false);

		return new RustVariableRef(currentCfg, locationOf(ctx, filePath), ctx.ident().getText(), false);
	}

	@Override
	public List<Expression> visitItem_macro_tail(Item_macro_tailContext ctx) {
		if (ctx.tt_parens() != null)
			return visitTt_parens(ctx.tt_parens());
		else if (ctx.tt_brackets() != null)
			return visitTt_brackets(ctx.tt_brackets());
		else
			return visitTt_block(ctx.tt_block());
	}

	@Override
	public Object visitExtern_crate(Extern_crateContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitUse_decl(Use_declContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitUse_path(Use_pathContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitUse_suffix(Use_suffixContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitUse_item(Use_itemContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitUse_item_list(Use_item_listContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitRename(RenameContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitMod_decl_short(Mod_decl_shortContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitMod_decl(Mod_declContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitExtern_mod(Extern_modContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Void visitForeign_item(Foreign_itemContext ctx) {
		if (ctx.foreign_item_tail() != null) {
			visitForeign_item_tail(ctx.foreign_item_tail());

			return null;
		} else
			throw new UnsupportedOperationException(
					"As of now, this frontend supports only foreign function interfaces and nothing more. Unsable to parse this program");
	}

	@Override
	public Void visitForeign_item_tail(Foreign_item_tailContext ctx) {
		if (ctx.foreign_fn_decl() != null) {
			CodeMemberDescriptor foreignSignature = visitForeign_fn_decl(ctx.foreign_fn_decl());

			unit.addCodeMember(new AbstractCodeMember(foreignSignature));
		} else if (ctx.children.get(0).getText().equals("static")) {

			// TODO: figure out how to insert mutable in Globals
			boolean mutable = false;
			if (ctx.children.get(1).getText().equals("mut"))
				mutable = true;

			Type type = new RustTypeVisitor(filePath, unit, program).visitTy_sum(ctx.ty_sum());
			unit.addGlobal(new Global(locationOf(ctx, filePath), unit, ctx.ident().getText(), true, type));
		} else if (ctx.children.get(0).getText().equals("type")) {
			RustForeignType foreignType = new RustForeignType(ctx.ident().getText());
			RustForeignType.lookup(ctx.ident().getText(), foreignType);

		} else
			throw new UnsupportedOperationException(
					"As of now, this frontend supports only foreign function interfaces and nothing more. Unsable to parse this program");

		return null;
	}

	@Override
	public Object visitStatic_decl(Static_declContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	/**
	 * Yields the associated constant declared by {@code ctx} (in an
	 * {@code impl} block), as a global of the current unit. The value of the
	 * constant is not tracked yet.
	 * 
	 * @param ctx the declaration of the constant
	 * 
	 * @return the global representing the constant
	 */
	@Override
	public Global visitConst_decl(Const_declContext ctx) {
		return constant(ctx, ctx.ident(), ctx.ty_sum());
	}

	/**
	 * Yields the associated constant declared by {@code ctx} (in a trait, with
	 * an optional default value), as a global of the current unit, or
	 * {@code null} if {@code ctx} does not declare a constant. The value of the
	 * constant is not tracked yet.
	 * 
	 * @param ctx the item of the trait
	 * 
	 * @return the global representing the constant, or {@code null}
	 */
	public Global visitTrait_const(Trait_itemContext ctx) {
		// only the production of constants has a type
		// ('const' ident ':' ty_sum const_default? ';')
		if (ctx.ty_sum() == null)
			return null;
		return constant(ctx, ctx.ident(), ctx.ty_sum());
	}

	private Global constant(ParserRuleContext ctx, IdentContext name, Ty_sumContext type) {
		return new Global(locationOf(ctx, filePath), unit, name.getText(), false,
				new RustTypeVisitor(filePath, unit, program).visitTy_sum(type));
	}

	@Override
	public CFG visitMethod_decl(Method_declContext ctx) {
		RustCFGFactory factory = new RustCFGFactory();

		RustFunctionDecoratorKeeper decorators = visitFn_head(ctx.fn_head());
		factory.setDecorators(decorators);

		Type returnType = RustUnitType.getInstance();
		if (ctx.fn_rtype() != null)
			returnType = new RustTypeVisitor(filePath, unit, program).visitFn_rtype(ctx.fn_rtype());

		if (returnType.isInMemoryType())
			returnType = new ReferenceType(returnType);

		List<RustParameter> parameters = new ArrayList<>();
		if (ctx.method_param_list() != null)
			parameters = visitMethod_param_list(ctx.method_param_list());
		Parameter[] parametersArray = parameters.toArray(new Parameter[0]);

		boolean isInstance = false;
		if (parameters.size() > 0 && parameters.get(0) != null && parameters.get(0).getName().equals("self"))
			isInstance = true;

		CodeMemberDescriptor cfgDesc = new CodeMemberDescriptor(locationOf(ctx, filePath), unit, isInstance,
				decorators.getName(), returnType, parametersArray);
		factory.setDescriptor(cfgDesc);

		RustCFG rustCFG = factory.produce();
		currentCfg = rustCFG;
		collectBorrowedVariables(ctx.block_with_inner_attrs(), parametersArray);

		Pair<Statement, Statement> block = visitBlock_with_inner_attrs(ctx.block_with_inner_attrs());
		currentCfg.getEntrypoints().add(block.getLeft());

		rustCFG.finalize(ctx);

		return rustCFG;
	}

	@Override
	public CodeMember visitTrait_method_decl(Trait_method_declContext ctx) {
		RustFunctionDecoratorKeeper head = visitFn_head(ctx.fn_head());

		List<Parameter> parameters = new ArrayList<>();
		if (ctx.trait_method_param_list() != null)
			parameters = visitTrait_method_param_list(ctx.trait_method_param_list());
		Parameter[] parametersArray = parameters.toArray(new Parameter[0]);

		Type returnType = RustUnitType.getInstance();
		if (ctx.rtype() != null)
			returnType = new RustTypeVisitor(filePath, unit, program).visitRtype(ctx.rtype());

		boolean isInstance = false;
		if (parameters.size() > 0 && parameters.get(0) != null && parameters.get(0).getName().equals("self"))
			isInstance = true;

		CodeMemberDescriptor descriptor = new RustCodeMememberDescriptor(locationOf(ctx, filePath), unit, isInstance,
				head.getName(), returnType, head.isUnsafe(), parametersArray);

		// TODO Skipping where_clause?
		if (ctx.block_with_inner_attrs() != null) {

			currentCfg = new RustCFG(descriptor, head.isUnsafe());
			collectBorrowedVariables(ctx.block_with_inner_attrs(), parametersArray);

			Pair<Statement, Statement> body = visitBlock_with_inner_attrs(ctx.block_with_inner_attrs());
			currentCfg.getEntrypoints().add(body.getLeft());

			return currentCfg;
		} else {
			return new AbstractCodeMember(descriptor);
		}
	}

	@Override
	public CodeMemberDescriptor visitForeign_fn_decl(Foreign_fn_declContext ctx) {
		// TODO: parse where_clause?

		RustFunctionDecoratorKeeper decorators = visitFn_head(ctx.fn_head());

		Type returnType = RustUnitType.getInstance();
		if (ctx.rtype() != null)
			returnType = new RustTypeVisitor(filePath, unit, program).visitRtype(ctx.rtype());

		if (returnType.isInMemoryType())
			returnType = new ReferenceType(returnType);

		List<RustParameter> parameters = new ArrayList<>();
		if (ctx.variadic_param_list() != null)
			parameters = visitVariadic_param_list(ctx.variadic_param_list());
		Parameter[] parametersArray = parameters.toArray(new Parameter[0]);

		CodeMemberDescriptor cfgDesc = new RustCodeMememberDescriptor(locationOf(ctx, filePath), unit, false,
				decorators.getName(), returnType, decorators.isUnsafe(), parametersArray);

		return cfgDesc;
	}

	@Override
	public RustFunctionDecoratorKeeper visitFn_head(Fn_headContext ctx) {

		// TODO the implementation of this object need to change in the future
		RustFunctionDecoratorKeeper decorators = new RustFunctionDecoratorKeeper();

		for (ParseTree child : ctx.children) {
			// TODO missing parsing of 'const'? 'unsafe'? extern_abi? 'fn' ident
			// ty_params?
			if (child.getText().equals("unsafe")) {
				decorators.setUnsafe(false);
			}

			if (child == ctx.ident()) {
				decorators.setName(ctx.ident().getText());
			}
		}

		return decorators;
	}

	@Override
	public RustParameter visitParam(ParamContext ctx) {
		Type type = visitParam_ty(ctx.param_ty());

		boolean mutability = false;
		String name = "_";
		if (ctx.pat().pat_no_mut() != null) {
			Pat_no_mutContext textTokens = ctx.pat().pat_no_mut();
			for (int i = 0; i < textTokens.getChildCount(); ++i) {
				if (textTokens.getChild(i).getText().equals("ref") || textTokens.getChild(i).getText().equals("&")) {
					if (textTokens.getChild(i + 1).getText().equals("mut")) {
						type = new RustReferenceType(type, true);
						i++;
					} else {
						type = new RustReferenceType(type, false);
					}
				} else {
					name = textTokens.getChild(i).getText();
					break;
				}
			}
		} else {
			mutability = true;
			name = ctx.pat().ident().getText();
		}

		return new RustParameter(locationOf(ctx, filePath), name, type, mutability);
	}

	@Override
	public Type visitParam_ty(Param_tyContext ctx) {
		// TODO skipping second production
		return new RustTypeVisitor(filePath, unit, program).visitTy_sum(ctx.ty_sum());
	}

	@Override
	public List<RustParameter> visitParam_list(Param_listContext ctx) {
		List<RustParameter> parameters = new ArrayList<>();

		for (ParamContext pCtx : ctx.param())
			parameters.add(visitParam(pCtx));

		return parameters;
	}

	@Override
	public List<RustParameter> visitVariadic_param_list(Variadic_param_listContext ctx) {
		// TODO: not parsing the varaidic part: (',' '...')? ','?
		List<RustParameter> parameters = new ArrayList<>();

		for (ParamContext pCtx : ctx.param())
			parameters.add(visitParam(pCtx));

		return parameters;
	}

	@Override
	public Object visitVariadic_param_list_names_optional(Variadic_param_list_names_optionalContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public RustParameter visitSelf_param(Self_paramContext ctx) {
		Type type;
		if (unit instanceof RustTraitUnit)
			type = RustTraitType.get(unit.getName());
		else if (unit instanceof CompilationUnit) // struct case
			type = RustStructType.get(unit.getName());
		else if (unit instanceof RustEnumUnit)
			type = RustEnumType.get(unit.getName());
		else
			type = Untyped.INSTANCE;

		boolean mutability = false;
		if (ctx.getChild(0).getText().equals("&")) {
			// TODO Skipping Lifetime? in the second production
			if (ctx.getChildCount() >= 3 && ctx.getChild(2).getText().equals("mut"))
				mutability = true;

			type = new RustReferenceType(type, mutability);

			return new RustParameter(locationOf(ctx, filePath), "self", type, false);
		} else {
			if (ctx.getChild(0).getText().equals("mut"))
				mutability = true;

			return new RustParameter(locationOf(ctx, filePath), "self", type, mutability);
		}
	}

	@Override
	public List<RustParameter> visitMethod_param_list(Method_param_listContext ctx) {
		List<RustParameter> parameters = new ArrayList<>();

		if (ctx.self_param() != null) {
			parameters.add(visitSelf_param(ctx.self_param()));
		}

		for (ParamContext pCtx : ctx.param())
			parameters.add(visitParam(pCtx));

		return parameters;
	}

	@Override
	public Parameter visitTrait_method_param(Trait_method_paramContext ctx) {
		Type type = new RustTypeVisitor(filePath, unit, program).visitTy_sum(ctx.ty_sum());
		String name = visitRestricted_pat(ctx.restricted_pat());

		return new Parameter(locationOf(ctx, filePath), name, type);
	}

	@Override
	public String visitRestricted_pat(Restricted_patContext ctx) {
		// TODO Skipping first part of production
		return ctx.getText().equals("_") ? "_" : ctx.ident().getText();
	}

	@Override
	public List<Parameter> visitTrait_method_param_list(Trait_method_param_listContext ctx) {
		List<Parameter> parameters = new ArrayList<>();

		if (ctx.self_param() != null)
			parameters.add(visitSelf_param(ctx.self_param()));

		for (Trait_method_paramContext tmpCtx : ctx.trait_method_param())
			parameters.add(visitTrait_method_param(tmpCtx));

		return parameters;
	}

	@Override
	public Object visitType_decl(Type_declContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitTuple_struct_field(Tuple_struct_fieldContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitTuple_struct_field_list(Tuple_struct_field_listContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitUnion_decl(Union_declContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public CodeMember visitTrait_item(Trait_itemContext ctx) {
		// trait_item
		// : attr* 'type' ident colon_bound? ty_default? ';'
		// | attr* 'const' ident ':' ty_sum const_default? ';'
		// | attr* trait_method_decl
		// | attr* item_macro_path '!' item_macro_tail

		// Currently taking into account only the third production
		// trait_method_decl and skipping attr*
		if (ctx.trait_method_decl() != null)
			return visitTrait_method_decl(ctx.trait_method_decl());

		return null;
	}

	@Override
	public Object visitTy_default(Ty_defaultContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitConst_default(Const_defaultContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public List<CFG> visitImpl_block(Impl_blockContext ctx) {
		// TODO Ignoring: 'unsafe'?, ty_params? where_clause?
		List<CFG> impls = new ArrayList<>();
		for (Impl_itemContext fdCtx : ctx.impl_item()) {
			CFG visitedCfg = visitImpl_item(fdCtx);
			// constants are added to the unit as globals
			if (visitedCfg != null)
				impls.add(visitedCfg);
		}

		return impls;
	}

	@Override
	public CFG visitImpl_item(Impl_itemContext ctx) {
		// TODO skipping attr* and visibility?
		return visitImpl_item_tail(ctx.impl_item_tail());
	}

	@Override
	public CFG visitImpl_item_tail(Impl_item_tailContext ctx) {
		if (ctx.method_decl() != null)
			return visitMethod_decl(ctx.method_decl());

		if (ctx.const_decl() != null) {
			unit.addGlobal(visitConst_decl(ctx.const_decl()));
			return null;
		}

		throw new UnsupportedOperationException(
				"Associated types and macros in impl blocks are not supported: " + ctx.getText());
	}

	@Override
	public Statement visitAttr(AttrContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitInner_attr(Inner_attrContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public List<Expression> visitTt(TtContext ctx) {
		if (ctx.tt_delimited() != null)
			return visitTt_delimited(ctx.tt_delimited());
		throw new UnsupportedOperationException("Parsing should not reach this location");
	}

	@Override
	public List<Expression> visitTt_delimited(Tt_delimitedContext ctx) {
		if (ctx.tt_parens() != null)
			return visitTt_parens(ctx.tt_parens());
		else if (ctx.tt_brackets() != null)
			return visitTt_brackets(ctx.tt_brackets());
		else
			return visitTt_block(ctx.tt_block());
	}

	/**
	 * Parses the arguments inside a tt block (e.g. a macro call) and returns
	 * them.
	 * 
	 * @param ctx the context to be used
	 * 
	 * @return a {@link List} of {@link Expression} that signifies the macro
	 *             parameters
	 */
	private List<Expression> ttParseArguments(ParserRuleContext ctx) {
		String context = ctx.getText();
		// TODO this split is wonky in the way it works. For instance, it can
		// split correctly some strings e.g. ("results = {}", a) but sot others
		// e.g. ("clicked at x={}, y={}.", x, y).
		String[] args = context.substring(1, context.length() - 1).split(",");

		List<Expression> expressions = new ArrayList<>();

		if (!(args[0].isBlank())) { // avoid <EOF>
			for (String macroArg : args) {
				RustLexer lexer = new RustLexer(CharStreams.fromString(macroArg));
				RustParser parser = new RustParser(new CommonTokenStream(lexer));

				// TODO It seems from the grammar that it could be any kind of
				// block here, but for now we are restricting ourselves to the
				// expression parsing
				ParseTree tree = parser.expr();
				Expression expr = visitExpr((ExprContext) tree);
				expressions.add(expr);
			}
		}

		return expressions;
	}

	@Override
	public List<Expression> visitTt_parens(Tt_parensContext ctx) {
		return ttParseArguments(ctx);
	}

	@Override
	public List<Expression> visitTt_brackets(Tt_bracketsContext ctx) {
		return ttParseArguments(ctx);
	}

	@Override
	public List<Expression> visitTt_block(Tt_blockContext ctx) {
		return ttParseArguments(ctx);
	}

	@Override
	public List<Expression> visitMacro_tail(Macro_tailContext ctx) {
		return visitTt_delimited(ctx.tt_delimited());
	}

	@Override
	public Expression visitPath(PathContext ctx) {
		if (ctx.path_parent() != null) {
			Expression parent = visitPath_parent(ctx.path_parent());
			Expression child = visitPath_segment_no_super(ctx.path_segment_no_super());

			if (child instanceof RustVariableRef) {
				Global global = new Global(locationOf(ctx, filePath), program, child.toString(), true);
				Unit unit = program.getUnit(parent.toString());

				if (unit == null)
					throw new IllegalAccessError("Unable to find unit: " + parent.toString());

				return new AccessGlobal(currentCfg, locationOf(ctx, filePath), unit, global);
			}

			throw new UnsupportedOperationException(ctx.getText());
		}

		return visitPath_segment_no_super(ctx.path_segment_no_super());
	}

	@Override
	public Expression visitPath_parent(Path_parentContext ctx) {
		// TODO skipping "'<' ty_sum as_trait? '>'" production
		if (ctx.getChild(0).getText().equals("self")) {
			return new RustVariableRef(currentCfg, locationOf(ctx, filePath), "self", false);
		} else if (ctx.path_parent() == null) {
			return visitPath_segment(ctx.path_segment());
		}

		Expression child = visitPath_segment(ctx.path_segment());
		Expression parent = visitPath_parent(ctx.path_parent());

		if (child instanceof RustVariableRef) {
			Global global = new Global(locationOf(ctx, filePath), program, child.toString(), true);
			// TODO check if the toString is enough or it need something else
			Unit unit = program.getUnit(parent.toString());
			return new AccessGlobal(currentCfg, locationOf(ctx, filePath), unit, global);
		}

		throw new UnsupportedOperationException(ctx.getText());
	}

	@Override
	public Object visitAs_trait(As_traitContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Expression visitPath_segment(Path_segmentContext ctx) {
		if (ctx.path_segment_no_super() != null)
			return visitPath_segment_no_super(ctx.path_segment_no_super());

		return new RustVariableRef(currentCfg, locationOf(ctx, filePath), "super", false);
	}

	@Override
	public Expression visitPath_segment_no_super(Path_segment_no_superContext ctx) {
		// TODO: skipping ('::' ty_args)?
		return visitSimple_path_segment(ctx.simple_path_segment());
	}

	@Override
	public Expression visitSimple_path_segment(Simple_path_segmentContext ctx) {
		if (ctx.getChild(0).getText().equals("Self"))
			return new RustVariableRef(currentCfg, locationOf(ctx, filePath), "Self", false);

		return new RustVariableRef(currentCfg, locationOf(ctx, filePath), ctx.ident().getText(), false);
	}

	@Override
	public Object visitTy_path(Ty_pathContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitFor_lifetime(For_lifetimeContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitLifetime_def_list(Lifetime_def_listContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitLifetime_def(Lifetime_defContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitLifetime_bound(Lifetime_boundContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitTy_path_main(Ty_path_mainContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitTy_path_tail(Ty_path_tailContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitTy_path_parent(Ty_path_parentContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitTy_path_segment(Ty_path_segmentContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitTy_path_segment_no_super(Ty_path_segment_no_superContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitWhere_clause(Where_clauseContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitWhere_bound_list(Where_bound_listContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitWhere_bound(Where_boundContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitColon_bound(Colon_boundContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitBound(BoundContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitPrim_bound(Prim_boundContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Type visitTy(TyContext ctx) {
		return new RustTypeVisitor(filePath, unit, program).visitTy(ctx);
	}

	@Override
	public String visitMut_or_const(Mut_or_constContext ctx) {
		return ctx.getText().equals("mut") ? "mut" : "const";
	}

	@Override
	public Object visitExtern_abi(Extern_abiContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitTy_args(Ty_argsContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitLifetime_list(Lifetime_listContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitTy_arg(Ty_argContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitTy_arg_list(Ty_arg_listContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitTy_params(Ty_paramsContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitLifetime_param(Lifetime_paramContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitLifetime_param_list(Lifetime_param_listContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitTy_param(Ty_paramContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitTy_param_list(Ty_param_listContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Expression visitPat(PatContext ctx) {
		if (ctx.pat_no_mut() != null)
			return visitPat_no_mut(ctx.pat_no_mut());

		String name = ctx.ident().getText();

		if (ctx.pat() != null)
			// TODO Ignoring the meaning of ('@' pat)? part for now
			return visitPat(ctx.pat());

		return new RustVariableRef(currentCfg, locationOf(ctx, filePath), name, true);
	}

	@Override
	public Expression visitPat_no_mut(Pat_no_mutContext ctx) {
		if (ctx.pat_lit() != null)
			return visitPat_lit(ctx.pat_lit());

		if (ctx.ident() != null) {
			String name = ctx.ident().getText();
			Expression var = new RustVariableRef(currentCfg, locationOf(ctx, filePath), name, false);

			if (ctx.pat() != null) {
				// TODO skipping the meaning of ('@' pat)?
				Expression pat = visitPat(ctx.pat());
			}

			if (ctx.getChild(0) != null && ctx.getChild(0).getText().equals("ref"))
				if (ctx.getChild(1) != null && ctx.getChild(1).getText().equals("mut"))
					return new RustRefExpression(currentCfg, locationOf(ctx, filePath),
							new RustVariableRef(currentCfg, locationOf(ctx, filePath), name, true), false);
				else
					return new RustRefExpression(currentCfg, locationOf(ctx, filePath),
							new RustVariableRef(currentCfg, locationOf(ctx, filePath), name, false), false);
			else
				return var;
		}

		if (ctx.pat() != null) {
			if (ctx.pat_fields() != null) {
				Expression name = visitPath(ctx.path());
				List<Pair<String, Expression>> fields = visitPat_fields(ctx.pat_fields());

				List<String> fieldNames = new ArrayList<>();
				List<Expression> fieldValues = new ArrayList<>();
				for (Pair<String, Expression> field : fields) {
					fieldNames.add(field.getLeft());
					fieldValues.add(field.getRight());
				}

				RustStructType struct = RustStructType.lookup(name.toString(), unit);

				return new RustStructLiteral(currentCfg, locationOf(ctx, filePath), struct,
						fieldNames.toArray(new String[0]),
						fieldValues.toArray(new Expression[0]));
			}

			// The grammar says there is a bug here, skipping
			return null;
		}

		if (ctx.path() != null && ctx.macro_tail() == null) {
			Expression path = visitPath(ctx.path());
			AccessGlobal accessedPath = (AccessGlobal) path;
			String typeName = accessedPath.getContainer().getName();
			String variantName = accessedPath.getTarget().getName();

			// It is safe to leave this result = null because it is meant to be
			// used only in the two cases below
			Expression result = null;

			if (ctx.children.size() > 1) {
				if (ctx.children.get(1).getText().equals("(")) {
					if (ctx.pat_list_with_dots() != null) {
						List<Expression> lhs = visitPat_list_with_dots(ctx.pat_list_with_dots());

						RustEnumType enumType = RustEnumType.get(typeName);
						if (RustEnumType.has(typeName)) {
							result = new RustEnumTupleLiteral(currentCfg, locationOf(ctx, filePath),
									lhs.toArray(new Expression[0]), variantName, enumType);
						}
					}
				}

				if (ctx.children.get(1).getText().equals("{")) {
					if (ctx.pat_fields() != null) {
						List<Pair<String, Expression>> fields = visitPat_fields(ctx.pat_fields());

						List<String> fieldNames = new ArrayList<>();
						List<Expression> fieldValues = new ArrayList<>();
						for (Pair<String, Expression> field : fields) {
							fieldNames.add(field.getLeft());
							fieldValues.add(field.getRight());
						}

						RustEnumType enumType = RustEnumType.get(typeName);

						if (RustEnumType.has(typeName)) {
							result = new RustEnumStructLiteral(
									currentCfg, locationOf(ctx, filePath), fieldNames.toArray(new String[0]),
									fieldValues.toArray(new Expression[0]), variantName, enumType);
						}
					}
				}

				// Check if field are assignable
				Type type = result.getStaticType();
				RustEnumUnit ecu = ((RustEnumType) type).getUnit();
				@SuppressWarnings("unchecked")
				// This cast is safe because there are 3 types of
				// RustEnumLiteral, two of them use NaryExpression,
				// which are the exact ones that are matched here. The remaining
				// one uses String but it is checked, but because of that is
				// treated differently and not here
				RustEnumLiteral<NaryExpression> literalVariant = (RustEnumLiteral<NaryExpression>) result;

				boolean fieldMatched = ecu.getVariants().stream()
						.anyMatch(variant -> literalVariant.isInstanceOf(variant));

				if (!fieldMatched)
					throw new UnsupportedOperationException("Use of undeclared struct field in " + result);

				return result;
			}

			if (ctx.macro_tail() != null) {
				List<Expression> macroTail = visitMacro_tail(ctx.macro_tail());

				return new UnresolvedCall(currentCfg, locationOf(ctx, filePath), CallType.STATIC, null,
						path.toString() + "!", RustFrontend.EVALUATION_ORDER, callType(path.toString() + "!"),
						macroTail.toArray(new Expression[0]));

			}

			// Simple enum variant case
			RustEnumType enumType = RustEnumType.get(typeName);
			RustEnumSimpleLiteral esl = new RustEnumSimpleLiteral(currentCfg, locationOf(ctx, filePath), variantName,
					enumType);

			// Check if field are assignable
			boolean fieldMatched = enumType.getUnit().getVariants().stream()
					.anyMatch(variant -> esl.isInstanceOf(variant));

			if (!fieldMatched)
				throw new UnsupportedOperationException("Use of undeclared struct field in " + esl);

			return esl;
		}

		switch (ctx.getChild(0).getText()) {
		case "_":
			// This is often used as a placeholder but has different meaning
			// depending on the caller function
			return new VariableRef(currentCfg, locationOf(ctx, filePath), "_");
		case "(":
			return visitPat_list_with_dots(ctx.pat_list_with_dots()).get(0);
		case "[":
			return visitPat_elt_list(ctx.pat_elt_list());
		case "&":
			if (ctx.getChild(1).getText().equals("mut"))
				return new RustRefExpression(currentCfg, locationOf(ctx, filePath), visitPat(ctx.pat()), true);

			return visitPat_no_mut(ctx.pat_no_mut());
		case "&&":
			if (ctx.getChild(1).getText().equals("mut"))
				return new RustDoubleRefExpression(currentCfg, locationOf(ctx, filePath), visitPat(ctx.pat()), true);

			return new RustDoubleRefExpression(currentCfg, locationOf(ctx, filePath), visitPat_no_mut(ctx.pat_no_mut()),
					false);
		case "box":
			return new RustBoxExpression(currentCfg, locationOf(ctx, filePath), visitPat(ctx.pat()));
		default:
			// TODO need to implement the other cases:
			// pat_no_mut
			// : pat_range_end '...' pat_range_end
			// | pat_range_end '..' pat_range_end
			return null;
		}
	}

	@Override
	public Object visitPat_range_end(Pat_range_endContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Expression visitPat_lit(Pat_litContext ctx) {
		Expression lit = visitLit(ctx.lit());
		if (ctx.getChild(0).getText().equals("-"))
			return new RustMinusExpression(currentCfg, locationOf(ctx, filePath), lit);

		return lit;
	}

	@Override
	public Expression visitPat_list(Pat_listContext ctx) {
		// TODO figure out what to do here
		for (PatContext patContext : ctx.pat()) {

		}
		return null;
	}

	@Override
	public List<Expression> visitPat_list_with_dots(Pat_list_with_dotsContext ctx) {
		if (ctx.pat() != null && ctx.pat().size() > 0) {

			List<Expression> exprs = new ArrayList<>();
			for (PatContext patContext : ctx.pat()) {
				Expression path = visitPat(patContext);
				exprs.add(path);
			}
			if (ctx.pat_list_dots_tail() != null) {
				exprs.addAll(visitPat_list_dots_tail(ctx.pat_list_dots_tail()));
			}

			return exprs;
		}

		if (ctx.pat_list_dots_tail() != null)
			return visitPat_list_dots_tail(ctx.pat_list_dots_tail());

		// Unreachable
		return null;
	}

	@Override
	public List<Expression> visitPat_list_dots_tail(Pat_list_dots_tailContext ctx) {
		List<Expression> result = new ArrayList<>();

		// TODO Missing Range Operator insertion here

		if (ctx.pat_list() != null)
			result.add(visitPat_list(ctx.pat_list()));

		return result;
	}

	@Override
	public Expression visitPat_elt(Pat_eltContext ctx) {
		if (ctx.pat() != null)
			return visitPat(ctx.pat());
		// TODO figure out what to do in the other case
		return null;
	}

	@Override
	public Expression visitPat_elt_list(Pat_elt_listContext ctx) {
		for (Pat_eltContext patContext : ctx.pat_elt()) {
			// TODO figure out what to do here
			Expression pat = visitPat_elt(patContext);
		}

		return null;
	}

	@Override
	public List<Pair<String, Expression>> visitPat_fields(Pat_fieldsContext ctx) {
		// TODO Skipping ".." first production
		// TODO Skipping all the terminal symbols in the second production

		List<Pair<String, Expression>> result = new ArrayList<>();
		for (Pat_fieldContext pfCtx : ctx.pat_field()) {
			result.add(visitPat_field(pfCtx));
		}

		return result;
	}

	@Override
	public Pair<String, Expression> visitPat_field(Pat_fieldContext ctx) {
		String name = ctx.ident().getText();
		Expression value = null;

		if (ctx.pat() != null) {
			value = visitPat(ctx.pat());
			return Pair.of(name, value);
		}

		if (ctx.getChild(3) != null && ctx.getChild(3).getText().equals("mut"))
			value = new RustVariableRef(currentCfg, locationOf(ctx, filePath), name, true);
		else
			value = new RustVariableRef(currentCfg, locationOf(ctx, filePath), name, false);

		// The "ref" on the lhs of an expression is equivalent to a "&" on the
		// rhs
		// https://doc.rust-lang.org/rust-by-example/scope/borrow/ref.html
		if (ctx.getChild(2) != null && ctx.getChild(2).getText().equals("ref"))
			value = new RustRefExpression(currentCfg, locationOf(ctx, filePath), value, false);

		if (ctx.getChild(1) != null && ctx.getChild(1).getText().equals("box"))
			value = new RustBoxExpression(currentCfg, locationOf(ctx, filePath), value);

		return Pair.of(name, value);
	}

	@Override
	public Expression visitExpr(ExprContext ctx) {
		return visitAssign_expr(ctx.assign_expr());
	}

	@Override
	public Expression visitExpr_no_struct(Expr_no_structContext ctx) {
		return visitAssign_expr_no_struct(ctx.assign_expr_no_struct());
	}

	@Override
	public List<Expression> visitExpr_list(Expr_listContext ctx) {
		List<Expression> exprs = new ArrayList<>();
		for (ExprContext exprCtx : ctx.expr())
			exprs.add(visitExpr(exprCtx));

		return exprs;
	}

	@Override
	public Pair<Statement, Statement> visitBlock(BlockContext ctx) {
		Statement entryStmt = null;
		Statement lastStmt = null;

		for (StmtContext stmt : ctx.stmt()) {
			Pair<Statement, Statement> currentStmt = visitStmt(stmt);

			if (lastStmt != null)
				currentCfg.addEdge(new SequentialEdge(lastStmt, currentStmt.getLeft()));
			else
				entryStmt = currentStmt.getLeft();

			lastStmt = currentStmt.getRight();
		}

		if (ctx.expr() != null) {
			Expression expr = visitExpr(ctx.expr());

			// break and continue end the block without yielding a value
			if (expr.breaksControlFlow() || expr.continuesControlFlow()) {
				currentCfg.addNode(expr);
				if (entryStmt == null)
					return Pair.of(expr, expr);
				currentCfg.addEdge(new SequentialEdge(lastStmt, expr));
				return Pair.of(entryStmt, expr);
			}
			RustReturnKeeper ret = new RustReturnKeeper(currentCfg, locationOf(ctx, filePath), expr);

			currentCfg.addNode(ret);

			if (entryStmt == null)
				return Pair.of(ret, ret);

			currentCfg.addEdge(new SequentialEdge(lastStmt, ret));
		}

		if (ctx.expr() == null && ctx.stmt().size() == 0) {
			NoOp noOp = new NoOp(currentCfg, locationOf(ctx, filePath));
			currentCfg.addNode(noOp);

			entryStmt = noOp;
			lastStmt = noOp;
		}

		return Pair.of(entryStmt, lastStmt);
	}

	@Override
	public Pair<Statement, Statement> visitBlock_with_inner_attrs(Block_with_inner_attrsContext ctx) {
		// TODO: skipping inner attributes for the moment
		Statement entryStmt = null;
		Statement lastStmt = null;

		for (StmtContext stmt : ctx.stmt()) {
			Pair<Statement, Statement> currentStmt = visitStmt(stmt);

			if (lastStmt != null)
				currentCfg.addEdge(new SequentialEdge(lastStmt, currentStmt.getLeft()));
			else
				entryStmt = currentStmt.getLeft();

			lastStmt = currentStmt.getRight();
		}

		// This expr is the one of return from a function
		if (ctx.expr() != null) {
			Expression expr = visitExpr(ctx.expr());

			// break and continue end the block without yielding a value
			if (expr.breaksControlFlow() || expr.continuesControlFlow()) {
				currentCfg.addNode(expr);
				if (entryStmt == null)
					return Pair.of(expr, expr);
				currentCfg.addEdge(new SequentialEdge(lastStmt, expr));
				return Pair.of(entryStmt, expr);
			}

			RustReturnKeeper ret;
			if (expr instanceof RustReturnKeeper)
				ret = (RustReturnKeeper) expr;
			else
				ret = new RustReturnKeeper(currentCfg, locationOf(ctx, filePath), expr);

			currentCfg.addNode(ret);

			if (entryStmt == null) {
				return Pair.of(ret, ret);
			}

			currentCfg.addEdge(new SequentialEdge(lastStmt, ret));
		}

		if (ctx.expr() == null && ctx.stmt().size() == 0) {
			NoOp noOp = new NoOp(currentCfg, locationOf(ctx, filePath));
			currentCfg.addNode(noOp);

			entryStmt = noOp;
			lastStmt = noOp;
		}

		return Pair.of(entryStmt, lastStmt);
	}

	@Override
	public Expression visitItem(ItemContext ctx) {
		// Note that this function is an extract of what can be found in
		// RustFrontend::visitItem but limited only to macro parsing.
		// This function is redefined here mainly to avoid co-dependence between
		// this class and the RustFrontend.

		if (ctx.item_macro_use() == null)
			throw new UnsupportedOperationException(
					"Parsing shouldn't be here - visitItem() function was called but there is no macro rule to parse");

		// Both macro definitions and calls are here
		// TODO parsing only calls for now
		return visitItem_macro_use(ctx.item_macro_use());
	}

	@Override
	public Pair<Statement, Statement> visitStmt(StmtContext ctx) {
		if (ctx.getText().equals(";")) {
			NoOp noOp = new NoOp(currentCfg, locationOf(ctx, filePath));

			currentCfg.addNode(noOp);

			return Pair.of(noOp, noOp);
		}

		if (ctx.item() != null) {
			Expression expr = visitItem(ctx.item());
			currentCfg.addNode(expr);
			return Pair.of(expr, expr);
		} else
			return visitStmt_tail(ctx.stmt_tail());
	}

	@Override
	public Pair<Statement, Statement> visitStmt_tail(Stmt_tailContext ctx) {
		if (ctx.getChild(0) instanceof ExprContext) {
			Statement expr = visitExpr(ctx.expr());
			currentCfg.addNode(expr);
			return Pair.of(expr, expr);
		}

		// TODO figure out what to do here
		for (AttrContext attr : ctx.attr()) {
			break;
		}

		if (ctx.pat() != null) {
			Expression lhs = visitPat(ctx.pat());

			Type type = (ctx.ty() == null ? Untyped.INSTANCE : visitTy(ctx.ty()));

			// TODO do not take into account the attr part for now
			if (ctx.expr() != null) {
				Expression rhs = visitExpr(ctx.expr());
				if (lhs instanceof RustVariableRef && rhs instanceof RustArrayLiteral
						&& type instanceof RustArrayType) {
					Type innerType = ((RustArrayType) type).getInnerType();
					((RustArrayLiteral) rhs).setInnerTypeCastTo(innerType);
				}

				if (type.equals(Untyped.INSTANCE) && !rhs.getStaticType().equals(Untyped.INSTANCE))
					type = rhs.getStaticType();

				VariableRef var;
				if (lhs instanceof RustVariableRef) {
					RustVariableRef v = (RustVariableRef) lhs;
					var = new RustVariableRef(currentCfg, locationOf(ctx, filePath), v.getName(), v.isMutable(), type);
				} else
					throw new UnsupportedOperationException("Unsupported translation: " + ctx.getText());

				RustLetAssignment assigment = new RustLetAssignment(currentCfg, locationOf(ctx, filePath), var, rhs);
				currentCfg.addNode(assigment);

				return Pair.of(assigment, assigment);
			}

			VariableRef var = new VariableRef(currentCfg, locationOf(ctx, filePath), lhs.toString(), type);
			currentCfg.addNode(var);
			return Pair.of(var, var);
		}

		// TODO do not take into account the attr part for now
		return visitBlocky_expr(ctx.blocky_expr());
	}

	@Override
	public Pair<Statement, Statement> visitBlocky_expr(Blocky_exprContext ctx) {
		if (ctx.getChild(0) instanceof Block_with_inner_attrsContext && ctx.block_with_inner_attrs() != null)
			return visitBlock_with_inner_attrs(ctx.block_with_inner_attrs());

		Statement firstStmt = null;
		Statement lastStmt = null;

		String loop_label = null;
		if (ctx.loop_label() != null) {
			loop_label = visitLoop_label(ctx.loop_label());
		}

		if (ctx.children.get(0).getText().equals("if")) {
			NoOp noOp = new NoOp(currentCfg, locationOf(ctx, filePath));
			currentCfg.addNode(noOp);

			List<Expression> elseIfGuardList = new ArrayList<>();
			for (int i = 0; i < ctx.cond_or_pat().size(); ++i) {
				Cond_or_patContext copc = ctx.cond_or_pat().get(i);
				BlockContext thenBlock = ctx.block(i);

				Expression guard = visitCond_or_pat(copc);
				currentCfg.addNode(guard);

				Pair<Statement, Statement> trueBlock = visitBlock(thenBlock);

				currentCfg.addEdge(new TrueEdge(guard, trueBlock.getLeft()));
				currentCfg.addEdge(new SequentialEdge(trueBlock.getRight(), noOp));

				elseIfGuardList.add(guard);
			}

			for (int i = 0; i < elseIfGuardList.size() - 1; ++i) {
				currentCfg.addEdge(new FalseEdge(elseIfGuardList.get(i), elseIfGuardList.get(i + 1)));
			}

			if (ctx.children.get(ctx.children.size() - 2).getText().equals("else")) {
				BlockContext elseBlock = ctx.block().get(ctx.block().size() - 1);
				Pair<Statement, Statement> parsedElseBlock = visitBlock(elseBlock);

				currentCfg.addEdge(
						new FalseEdge(elseIfGuardList.get(elseIfGuardList.size() - 1), parsedElseBlock.getLeft()));

				currentCfg.addEdge(new SequentialEdge(parsedElseBlock.getRight(), noOp));

			} else {
				currentCfg.addEdge(new FalseEdge(elseIfGuardList.get(elseIfGuardList.size() - 1), noOp));
			}

			firstStmt = elseIfGuardList.get(0);
			lastStmt = noOp;
		} else if (ctx.children.get(0).getText().equals("match")) {
			Expression expression = visitExpr_no_struct(ctx.expr_no_struct());

			NoOp ending = new NoOp(currentCfg, locationOf(ctx, filePath));
			currentCfg.addNode(ending);

			// TODO skipping expr_inner_attrs?
			if (ctx.match_arms() != null) {
				List<Triple<List<RustMatchKeeper>, Statement, Statement>> matchArms = visitMatch_arms(ctx.match_arms());

				List<Triple<Expression, Statement, Statement>> resolvedMatchArms = new LinkedList<>();
				for (Triple<List<RustMatchKeeper>, Statement, Statement> arm : matchArms) {

					Expression guardAccumulator = arm.getLeft().get(0).get();
					/*
					 * A condition inside a match arm can be a '_' (underscore),
					 * which is a catch-all. Since the grammar parses the
					 * underscore with the same rules that uses to parse
					 * variable identifiers, here we can check the variable
					 * type; if it is a VariableRef with identifier as "_", then
					 * we are sure that this is a catch-all. We substitute it
					 * with a RustBoolean true.
					 */
					if (!(guardAccumulator instanceof VariableRef
							&& ((VariableRef) guardAccumulator).getName().equals("_")))
						guardAccumulator = new RustEqualExpression(currentCfg, locationOf(ctx, filePath), expression,
								guardAccumulator);

					for (RustMatchKeeper guard : arm.getLeft().subList(1, arm.getLeft().size())) {
						if (guard instanceof RustMatchOrKeeper) {
							Expression equality;
							if (guard.get() instanceof VariableRef
									&& ((VariableRef) guard.get()).getName().equals("_")) {
								equality = new RustBoolean(currentCfg, locationOf(ctx, filePath), true);
							} else {
								equality = new RustEqualExpression(currentCfg, locationOf(ctx, filePath), expression,
										guard.get());
							}

							guardAccumulator = new RustOrExpression(currentCfg, locationOf(ctx, filePath),
									guardAccumulator, equality);
						} else { // RustMatchAndKeeper
							if (guardAccumulator instanceof VariableRef
									&& ((VariableRef) guardAccumulator).getName().equals("_")) {
								guardAccumulator = new RustBoolean(currentCfg, locationOf(ctx, filePath), true);
							}

							guardAccumulator = new RustAndExpression(currentCfg, locationOf(ctx, filePath),
									guardAccumulator, guard.get());
						}
					}

					currentCfg.addNode(guardAccumulator);
					resolvedMatchArms.add(Triple.of(guardAccumulator, arm.getMiddle(), arm.getRight()));
				}

				// Connect all (except the last one) nodes to the right side of
				// the arm and to one another
				for (int i = 0; i < resolvedMatchArms.size() - 1; ++i) {
					Triple<Expression, Statement, Statement> currentArm = resolvedMatchArms.get(i);

					currentCfg.addEdge(new TrueEdge(currentArm.getLeft(), currentArm.getMiddle()));

					if (currentArm.getLeft() instanceof VariableRef
							&& ((VariableRef) currentArm.getLeft()).getName().equals("_")) {
						// Since we found a catch-all, we remove all the
						// remaining dangling arms
						for (Triple<Expression, Statement, Statement> danglingArm : resolvedMatchArms.subList(i + 1,
								resolvedMatchArms.size())) {

							currentCfg.getNodeList().removeNode(danglingArm.getLeft());

							// Remove all node starting from the
							// danglingArm.getMiddle()
							removeFrom(danglingArm.getMiddle());
						}

						resolvedMatchArms = resolvedMatchArms.subList(0, i + 1);
						break;
					}

					currentCfg.addEdge(new FalseEdge(currentArm.getLeft(), resolvedMatchArms.get(i + 1).getLeft()));
				}

				// Connect last node
				Expression lastGuard = resolvedMatchArms.get(resolvedMatchArms.size() - 1).getLeft();
				Statement lastMiddle = resolvedMatchArms.get(resolvedMatchArms.size() - 1).getMiddle();
				boolean hasOnlyOneCatchAllArm = false;
				if (lastGuard instanceof VariableRef && ((VariableRef) lastGuard).getName().equals("_")) {
					// If the last element is a catch-all, we can directly skip
					// it and simplify the graph
					List<Edge> connectingEdges = new ArrayList<>(currentCfg.getIngoingEdges(lastGuard));

					if (connectingEdges.size() == 0)
						hasOnlyOneCatchAllArm = true;

					List<Pair<Statement, Edge>> sources = new ArrayList<>();
					for (Edge edge : connectingEdges)
						sources.add(Pair.of(edge.getSource(), edge));

					for (Pair<Statement, Edge> sourcePair : sources) {
						Statement source = sourcePair.getLeft();
						Edge edge = sourcePair.getRight();
						Edge newEdge = edge.newInstance(source, lastMiddle);

						currentCfg.addEdge(newEdge);
					}

					currentCfg.getNodeList().removeNode(lastGuard);

				} else {
					// Otherwise, we just connect the node to the ending NoOp
					// node
					currentCfg.addEdge(new TrueEdge(lastGuard, matchArms.get(matchArms.size() - 1).getMiddle()));
					currentCfg.addEdge(new FalseEdge(lastGuard, ending));
				}
				// Connect all the end of the block to the noOp
				for (Triple<Expression, Statement, Statement> arm : resolvedMatchArms)
					currentCfg.addEdge(new SequentialEdge(arm.getRight(), ending));

				firstStmt = hasOnlyOneCatchAllArm ? resolvedMatchArms.get(0).getMiddle()
						: resolvedMatchArms.get(0).getLeft();
				lastStmt = ending;

			} else {
				currentCfg.addNode(expression);
				firstStmt = expression;
				lastStmt = expression;
			}
		} else if ((loop_label == null && ctx.children.get(0).getText().equals("loop"))
				|| ctx.children.get(1).getText().equals("loop")) {
			loops.push(new ControlFlowTracker());
			Pair<Statement, Statement> stmt = visitBlock_with_inner_attrs(ctx.block_with_inner_attrs());

			RustBoolean guard = new RustBoolean(currentCfg, locationOf(ctx, filePath), true);
			currentCfg.addNode(guard);
			currentCfg.addLoopCondition(guard);

			NoOp noOp = new NoOp(currentCfg, locationOf(ctx, filePath));
			currentCfg.addNode(noOp);

			// the guard is always true: a loop is exited only through a break,
			// hence the statements following it are unreachable if it has none
			currentCfg.addEdge(new TrueEdge(guard, stmt.getLeft()));
			currentCfg.addEdge(new SequentialEdge(stmt.getRight(), guard));
			exitLoop(guard, noOp, guard, loop_label);

			firstStmt = guard;
			lastStmt = noOp;

		} else if ((loop_label == null && ctx.children.get(0).getText().equals("while"))
				|| ctx.children.get(1).getText().equals("while")) {
			Expression guard = visitCond_or_pat(ctx.cond_or_pat(0));
			currentCfg.addNode(guard);
			currentCfg.addLoopCondition(guard);

			loops.push(new ControlFlowTracker());
			Pair<Statement, Statement> body = visitBlock_with_inner_attrs(ctx.block_with_inner_attrs());

			NoOp noOp = new NoOp(currentCfg, locationOf(ctx, filePath));
			currentCfg.addNode(noOp);

			firstStmt = guard;
			currentCfg.addEdge(new TrueEdge(guard, body.getLeft()));
			currentCfg.addEdge(new FalseEdge(guard, noOp));
			currentCfg.addEdge(new SequentialEdge(body.getRight(), guard));
			exitLoop(guard, noOp, guard, loop_label);
			lastStmt = noOp;

		} else if ((loop_label == null && ctx.children.get(0).getText().equals("for"))
				|| ctx.children.get(1).getText().equals("for")) {

			// for pat in iterable { body } is compiled as
			// let iterator = iterable;
			// let pat = iterator.next();
			// while pat != None { body; pat = iterator.next(); }
			// where each loop has its own iterator variable, and each
			// expression is a distinct node located at the token it comes
			// from: the pattern, the iterable, 'in' (for the call to next()
			// at the end of each iteration) and 'for' (for the guard)

			// Note that this is enforced by the semantics to be a (list of)
			// identifiers.
			// TODO For now we can assume this is just a single identifier.
			String name = visitPat(ctx.pat()).toString();
			String iterator = "RUSTLISA_FRESH_" + iterators++;

			CodeLocation forLocation = locationOf(ctx, filePath);
			CodeLocation patLocation = locationOf(ctx.pat(), filePath);
			CodeLocation iterableLocation = locationOf(ctx.expr_no_struct(), filePath);
			TerminalNode in = ctx.children.stream()
					.filter(c -> c instanceof TerminalNode && c.getText().equals("in"))
					.map(TerminalNode.class::cast)
					.findFirst()
					.get();
			CodeLocation inLocation = new SourceCodeLocation(filePath, getLine(in), getCol(in));

			Expression range = visitExpr_no_struct(ctx.expr_no_struct());
			loops.push(new ControlFlowTracker());
			Pair<Statement, Statement> body = visitBlock_with_inner_attrs(ctx.block_with_inner_attrs());

			Expression freshAssignment = new RustLetAssignment(currentCfg, iterableLocation,
					new RustVariableRef(currentCfg, iterableLocation, iterator, false), range);
			currentCfg.addNode(freshAssignment);

			// TODO Keep in mind that next() returns a std::ops::Option which
			// is Some(n) if n is the next element of the sequence and None
			// otherwise.
			Expression forVarAssignment = new RustLetAssignment(currentCfg, patLocation,
					new RustVariableRef(currentCfg, patLocation, name, true),
					nextOf(iterator, patLocation));
			currentCfg.addNode(forVarAssignment);
			currentCfg.addEdge(new SequentialEdge(freshAssignment, forVarAssignment));

			// TODO NullLiteral here is to represent the None type, change this
			// in the future
			Expression guard = new RustNotEqualExpression(currentCfg, forLocation,
					new RustVariableRef(currentCfg, forLocation, name, true),
					new NullLiteral(currentCfg, forLocation));
			currentCfg.addNode(guard);
			currentCfg.addLoopCondition(guard);

			currentCfg.addEdge(new SequentialEdge(forVarAssignment, guard));

			NoOp noOp = new NoOp(currentCfg, forLocation);
			currentCfg.addNode(noOp);

			currentCfg.addEdge(new TrueEdge(guard, body.getLeft()));
			currentCfg.addEdge(new FalseEdge(guard, noOp));

			Expression increment = new RustAssignment(currentCfg, inLocation,
					new RustVariableRef(currentCfg, inLocation, name, true), Untyped.INSTANCE,
					nextOf(iterator, inLocation));
			currentCfg.addNode(increment);

			currentCfg.addEdge(new SequentialEdge(body.getRight(), increment));
			currentCfg.addEdge(new SequentialEdge(increment, guard));
			exitLoop(guard, noOp, increment, loop_label);

			firstStmt = freshAssignment;
			lastStmt = noOp;
		} else if (ctx.children.get(0).getText().equals("unsafe")) {
			RustUnsafeEnterStatement enter = new RustUnsafeEnterStatement(currentCfg, locationOf(ctx, filePath));

			Pair<Statement, Statement> body = visitBlock_with_inner_attrs(ctx.block_with_inner_attrs());

			currentCfg.addNode(enter);
			currentCfg.addEdge(new SequentialEdge(enter, body.getLeft()));

			firstStmt = enter;

			// In case of return expression as a last statement inside an unsafe
			// block, we do not consider a "unsafe exit" block
			if (body.getRight() instanceof RustReturnKeeper) {
				RustReturnKeeper oldReturn = (RustReturnKeeper) body.getRight();
				RustReturnKeeper newReturn = new RustReturnKeeper(currentCfg, locationOf(ctx, filePath),
						oldReturn.getSubExpression());

				currentCfg.addNode(newReturn);

				Collection<Edge> edges = currentCfg.getIngoingEdges(oldReturn);
				for (Edge e : edges) {
					currentCfg.getNodeList().removeEdge(e);
					Edge newEdge = e.newInstance(e.getSource(), newReturn);
					currentCfg.addEdge(newEdge);
				}

				lastStmt = body.getRight();
			} else {
				RustUnsafeExitStatement exit = new RustUnsafeExitStatement(currentCfg, locationOf(ctx, filePath),
						enter);
				currentCfg.addNode(exit);

				currentCfg.addEdge(new SequentialEdge(body.getRight(), exit));
				lastStmt = exit;
			}
		}

		return Pair.of(firstStmt, lastStmt);
	}

	@Override
	public Expression visitCond_or_pat(Cond_or_patContext ctx) {
		if (ctx.getChild(0).getText().equals("let")) {
			Expression pat = visitPat(ctx.pat());
			Expression expr = visitExpr(ctx.expr());

			return new RustDestructuringExpression(currentCfg, locationOf(ctx, filePath), pat, expr);
		}

		return visitExpr_no_struct(ctx.expr_no_struct());
	}

	@Override
	public String visitLoop_label(Loop_labelContext ctx) {
		return ctx.Lifetime().getText();
	}

	@Override
	public List<Triple<List<RustMatchKeeper>, Statement, Statement>> visitMatch_arms(Match_armsContext ctx) {

		// A list of: a list of guards, body.getLeft and body.getRight
		List<Triple<List<RustMatchKeeper>, Statement, Statement>> match = new ArrayList<>();

		List<RustMatchKeeper> guards = visitMatch_arm_intro(ctx.match_arm_intro());

		if (ctx.blocky_expr() != null) {
			Pair<Statement, Statement> body = visitBlocky_expr(ctx.blocky_expr());
			match.add(Triple.of(guards, body.getLeft(), body.getRight()));
		} else {
			Expression expr = visitExpr(ctx.expr());
			currentCfg.addNode(expr);
			Triple<List<RustMatchKeeper>, Statement, Statement> exprTriple = Triple.of(guards, expr, expr);
			match.add(exprTriple);
		}

		if (ctx.match_arms() != null)
			match.addAll(visitMatch_arms(ctx.match_arms()));

		return match;
	}

	@Override
	public List<RustMatchKeeper> visitMatch_arm_intro(Match_arm_introContext ctx) {
		List<RustMatchKeeper> guards = visitMatch_pat(ctx.match_pat());

		if (ctx.match_if_clause() != null)
			guards.add(visitMatch_if_clause(ctx.match_if_clause()));

		return guards;
	}

	@Override
	public List<RustMatchKeeper> visitMatch_pat(Match_patContext ctx) {
		List<RustMatchKeeper> result = new ArrayList<>();

		if (ctx.match_pat() != null)
			result.addAll(visitMatch_pat(ctx.match_pat()));

		Expression pat = visitPat(ctx.pat());
		result.add(new RustMatchOrKeeper(pat));
		return result;
	}

	@Override
	public RustMatchKeeper visitMatch_if_clause(Match_if_clauseContext ctx) {
		return new RustMatchAndKeeper(visitExpr(ctx.expr()));
	}

	@Override
	public Pair<Statement, Statement> visitExpr_attrs(Expr_attrsContext ctx) {
		Statement first = null;
		Statement previous = null;

		for (AttrContext attr : ctx.attr()) {
			Statement stmtAttr = visitAttr(attr);
			currentCfg.addNode(stmtAttr);

			if (first == null) {
				first = stmtAttr;
				previous = stmtAttr;
			} else {
				currentCfg.addEdge(new SequentialEdge(previous, stmtAttr));
				previous = stmtAttr;
			}
		}

		return Pair.of(first, previous);
	}

	@Override
	public Object visitExpr_inner_attrs(Expr_inner_attrsContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Expression visitPrim_expr(Prim_exprContext ctx) {
		if (ctx.prim_expr_no_struct() == null) {
			// TODO skipping expr_inner_attrs? part
			Expression path = visitPath(ctx.path());
			RustStructType structType = RustStructType.lookup(path.toString(), unit);

			if (ctx.fields() != null) {
				List<Pair<String, Expression>> fields = visitFields(ctx.fields());

				List<String> fieldNames = new ArrayList<>();
				List<Expression> fieldValues = new ArrayList<>();
				for (Pair<String, Expression> field : fields) {
					fieldNames.add(field.getLeft());
					fieldValues.add(field.getRight());
				}

				return new RustStructLiteral(currentCfg, locationOf(ctx, filePath), structType,
						fieldNames.toArray(new String[] {}), fieldValues.toArray(new Expression[] {}));

			} else // Still a struct parsing but with no fields inside
				return new RustStructLiteral(currentCfg, locationOf(ctx, filePath), structType, new String[] {},
						new Expression[] {});
		}

		return visitPrim_expr_no_struct(ctx.prim_expr_no_struct());
	}

	@Override
	public Expression visitPrim_expr_no_struct(Prim_expr_no_structContext ctx) {
		// TODO remaining production to parse:
		// | 'move'? closure_params closure_tail
		// | blocky_expr
		// | 'break' lifetime_or_expr?
		// | 'continue' Lifetime?

		if (ctx.getChild(0).getText().equals("(")) {
			// TODO Ignoring expr_inner_attrs? part

			if (ctx.expr().size() > 0 && ctx.expr().get(0) != null) {
				Expression expr = visitExpr(ctx.expr(0));

				if (ctx.expr_list() != null) {
					List<Expression> exprs = visitExpr_list(ctx.expr_list());
					exprs.add(0, expr);

					return new RustTupleLiteral(
							currentCfg, locationOf(ctx, filePath), exprs.stream().map(e -> e.getStaticType())
									.collect(Collectors.toList()).toArray(new Type[0]),
							exprs.toArray(new Expression[0]));
				}

				return expr;
			}

			return new RustUnitLiteral(currentCfg, locationOf(ctx, filePath));
		} else if (ctx.getChild(0).getText().equals("[")) {
			// TODO Ignoring expr_inner_attrs? part

			if (ctx.expr_list() != null) {
				List<Expression> exprs = visitExpr_list(ctx.expr_list());
				RustArrayType type = new RustArrayType(exprs.get(0).getStaticType(), exprs.size());
				return new RustArrayLiteral(currentCfg, locationOf(ctx, filePath), type,
						exprs.toArray(new Expression[0]));

			} else if (ctx.expr() != null) {
				Expression element = visitExpr(ctx.expr(0));

				// TODO considering only integer literal here
				Integer length = null;
				try {
					length = Integer.parseInt(ctx.expr(1).getText());
				} catch (NumberFormatException nfe) {
					return null;
				}
				Expression[] exprs = new Expression[length];
				Arrays.fill(exprs, element);

				return new RustArrayLiteral(currentCfg, locationOf(ctx, filePath), Untyped.INSTANCE, exprs);
			}

			return new RustArrayLiteral(currentCfg, locationOf(ctx, filePath), Untyped.INSTANCE, new Expression[0]);

		} else if (ctx.getChild(0).getText().equals("self")) {
			return new RustVariableRef(currentCfg, locationOf(ctx, filePath), "self", false);
		} else if (ctx.getChild(0).getText().equals("return")) {
			Expression returnValue = new RustUnitLiteral(currentCfg, locationOf(ctx, filePath));
			if (ctx.expr(0) != null)
				returnValue = visitExpr(ctx.expr(0));

			return new RustReturnKeeper(currentCfg, locationOf(ctx, filePath), returnValue);
		} else if (ctx.getChild(0).getText().equals("break")) {
			Lifetime_or_exprContext target = ctx.lifetime_or_expr();
			// TODO break with a value, that is the value of a loop expression
			if (target != null && target.Lifetime() == null)
				throw new UnsupportedOperationException("Break with a value is not supported: " + ctx.getText());
			String label = target == null ? null : target.Lifetime().getText();
			return jump(new RustBreak(currentCfg, locationOf(ctx, filePath), label), label);
		} else if (ctx.getChild(0).getText().equals("continue")) {
			String label = ctx.Lifetime() == null ? null : ctx.Lifetime().getText();
			return jump(new RustContinue(currentCfg, locationOf(ctx, filePath), label), label);
		} else if (ctx.blocky_expr() != null) {
			// TODO watch out for expression and statements
			// return visitBlocky_expr(ctx.blocky_expr());
		} else if (ctx.lit() != null) {
			return visitLit(ctx.lit());
		} else {
			Expression path = visitPath(ctx.path());

			if (ctx.macro_tail() != null) {
				List<Expression> macroTail = visitMacro_tail(ctx.macro_tail());

				return new UnresolvedCall(currentCfg, locationOf(ctx, filePath), CallType.STATIC, null,
						path.toString() + "!", RustFrontend.EVALUATION_ORDER, callType(path.toString() + "!"),
						macroTail.toArray(new Expression[0]));
			}
			return path;
		}

		// Unreachable
		throw new UnsupportedOperationException(
				"Something went wrong during parsing in RustCodeMememberVisitor::visitPrim_expr_no_struct");
	}

	@Override
	public Expression visitLit(LitContext ctx) {
		if (ctx.getText().equals("true"))
			return new RustBoolean(currentCfg, locationOf(ctx, filePath), true);
		else if (ctx.getText().equals("false"))
			return new RustBoolean(currentCfg, locationOf(ctx, filePath), false);
		else if (ctx.BareIntLit() != null)
			return new RustInteger(currentCfg, locationOf(ctx, filePath), Integer.parseInt(ctx.getText()));
		else if (ctx.FloatLit() != null)
			return new RustFloat(currentCfg, locationOf(ctx, filePath), Float.parseFloat(ctx.getText()));
		else if (ctx.StringLit() != null) {
			String strValue = ctx.StringLit().getText();
			return new RustString(currentCfg, locationOf(ctx, filePath), strValue.substring(1, strValue.length() - 1));
		} else if (ctx.CharLit() != null) {
			char charValue = ctx.CharLit().getText().charAt(1);
			return new RustChar(currentCfg, locationOf(ctx, filePath), charValue);
		}

		// TODO skipping FullIntLit, ByteLit, ByteStringLit
		return null;
	}

	@Override
	public Object visitClosure_params(Closure_paramsContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitClosure_param(Closure_paramContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitClosure_param_list(Closure_param_listContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitClosure_tail(Closure_tailContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitLifetime_or_expr(Lifetime_or_exprContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public List<Pair<String, Expression>> visitFields(FieldsContext ctx) {
		// TODO Skipping the first production and struct_update_base
		List<Pair<String, Expression>> fields = new ArrayList<>();
		for (FieldContext fctx : ctx.field())
			fields.add(visitField(fctx));

		return fields;
	}

	@Override
	public Object visitStruct_update_base(Struct_update_baseContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Pair<String, Expression> visitField(FieldContext ctx) {
		if (ctx.field_name() != null) {
			return Pair.of(ctx.field_name().getText(), visitExpr(ctx.expr()));
		} else {
			Expression expr = visitIdent(ctx.ident());
			return Pair.of(expr.toString(), expr);
		}
	}

	@Override
	public Expression visitField_name(Field_nameContext ctx) {
		if (ctx.ident() != null)
			return visitIdent(ctx.ident());
		else
			return new RustInteger(currentCfg, locationOf(ctx, filePath), Integer.parseInt(ctx.getText()));
	}

	/**
	 * Registers a {@code break} or a {@code continue} in the innermost loop
	 * being built: its outgoing edge is set when the loop is built.
	 * 
	 * @param jump  the {@code break} or {@code continue}
	 * @param label the label of its loop, or {@code null} for the innermost one
	 * 
	 * @return {@code jump}
	 */
	private Expression jump(Expression jump, String label) {
		if (loops.isEmpty())
			throw new UnsupportedOperationException(jump + " outside of a loop at " + jump.getLocation());
		loops.peek().addModifier(jump, label);
		return jump;
	}

	/**
	 * Connects the {@code break}s and {@code continue}s of the innermost loop
	 * being built to its targets, once its edges are all in place. The ones
	 * with the label of an enclosing loop are moved to that loop.
	 * 
	 * @param condition      the condition of the loop
	 * @param breakTarget    the statement following the loop
	 * @param continueTarget the statement starting the next iteration
	 * @param label          the label of the loop, or {@code null}
	 */
	private void exitLoop(Statement condition, Statement breakTarget, Statement continueTarget, String label) {
		ControlFlowTracker tracker = loops.pop();
		tracker.endControlFlowOf(currentCfg.getNodeList(), condition, breakTarget, continueTarget, label);
		for (Pair<Statement, String> jump : tracker.getModifiers()) {
			if (loops.isEmpty())
				throw new UnsupportedOperationException(
						"No loop labeled " + jump.getRight() + " for " + jump.getLeft() + " at "
								+ jump.getLeft().getLocation());
			loops.peek().addModifier(jump.getLeft(), jump.getRight());
		}
	}

	/**
	 * Yields a call to {@code next()} on the iterator of a {@code for} loop.
	 * 
	 * @param iterator the name of the variable holding the iterator
	 * @param location the location of the call
	 * 
	 * @return the call
	 */
	private UnresolvedCall nextOf(String iterator, CodeLocation location) {
		return new UnresolvedCall(currentCfg, location, CallType.INSTANCE, "", "next", RustFrontend.EVALUATION_ORDER,
				Untyped.INSTANCE, new RustVariableRef(currentCfg, location, iterator, false));
	}

	/**
	 * Yields an {@link Expression} which is the result of parsing the rule
	 * "post_expr[_no_struct] post_expr_tail".
	 * 
	 * @param ctx  the context used
	 * @param head the post_expr[_no_struct] part
	 * @param tail the post_expr_tail
	 * 
	 * @return the result of parsing the rule post_expr[_no_struct]
	 *             post_expr_tail
	 */
	private Expression postExprTailParser(ParserRuleContext ctx, Expression head, RustAccessResolverKeeper tail) {
		if (tail instanceof RustArrayAccessKeeper) {
			RustArrayAccessKeeper right = (RustArrayAccessKeeper) tail;
			return new RustArrayAccess(currentCfg, locationOf(ctx, filePath), head, right.getExpr());

		} else if (tail instanceof RustTupleAccessKeeper) {
			RustTupleAccessKeeper right = (RustTupleAccessKeeper) tail;

			return new RustTupleAccess(currentCfg, locationOf(ctx, filePath), head, right.getExpr());
		} else if (tail instanceof RustMethodKeeper) {
			RustMethodKeeper right = (RustMethodKeeper) tail;

			List<Expression> parameters = new ArrayList<>();
			parameters.add(head);
			parameters.addAll(right.getAccessParameter());

			UnresolvedCall methodCall = new UnresolvedCall(currentCfg, locationOf(ctx, filePath), CallType.INSTANCE, "",
					right.getMethodName(), RustFrontend.EVALUATION_ORDER, Untyped.INSTANCE,
					parameters.toArray(new Expression[0]));
			return methodCall;

		} else if (tail instanceof RustAttributeAccessKeeper) {
			RustAttributeAccessKeeper right = (RustAttributeAccessKeeper) tail;
			return new RustAccessMemberExpression(currentCfg, locationOf(ctx, filePath), head, right.getExpr());
		} else {
			RustFunctionCallKeeper right = (RustFunctionCallKeeper) tail;

			String receiverName = (head instanceof AccessGlobal ? ((AccessGlobal) head).getContainer().getName()
					: null);
			String targetName = (head instanceof AccessGlobal ? ((AccessGlobal) head).getTarget().getName()
					: head.toString());

			UnresolvedCall functionCall = new UnresolvedCall(currentCfg, locationOf(ctx, filePath), CallType.STATIC,
					receiverName, targetName, RustFrontend.EVALUATION_ORDER,
					receiverName == null ? callType(targetName) : Untyped.INSTANCE,
					right.getParameters().toArray(new Expression[0]));

			return functionCall;
		}
	}

	@Override
	public Expression visitPost_expr(Post_exprContext ctx) {
		if (ctx.prim_expr() != null)
			return visitPrim_expr(ctx.prim_expr());

		Expression head = visitPost_expr(ctx.post_expr());

		RustAccessResolverKeeper tail = visitPost_expr_tail(ctx.post_expr_tail());

		return postExprTailParser(ctx, head, tail);

	}

	@Override
	public RustAccessResolverKeeper visitPost_expr_tail(Post_expr_tailContext ctx) {
		switch (ctx.getChild(0).getText()) {
		case "?":
			// TODO should return the correct error handling operator on the
			// correct type
			return null;
		case "[":
			return new RustArrayAccessKeeper(visitExpr(ctx.expr()));
		case ".":
			if (ctx.BareIntLit() != null) {
				Expression position = new RustInteger(currentCfg, locationOf(ctx, filePath),
						Integer.parseInt(ctx.BareIntLit().getText()));

				return new RustTupleAccessKeeper(position);
			}

			// TODO skipping ty_args?

			String ident = ctx.ident().getText();

			// Method call with parameters
			if (ctx.expr_list() != null) {
				List<Expression> parameters = visitExpr_list(ctx.expr_list());
				return new RustMethodKeeper(ident, parameters);

				// Method call without parameters
			} else if (ctx.getChild(2) != null && ctx.getChild(2).getText().equals("("))
				return new RustMethodKeeper(ident, new ArrayList<Expression>());

			// Attribute access
			else {
				RustVariableRef attributeName = new RustVariableRef(currentCfg, locationOf(ctx, filePath), ident,
						false);
				return new RustAttributeAccessKeeper(attributeName);
			}
		case "(":
			if (ctx.expr_list() != null)
				return new RustFunctionCallKeeper(visitExpr_list(ctx.expr_list()));
			return new RustFunctionCallKeeper(new ArrayList<Expression>());
		}
		// Unreachable
		return null;
	}

	@Override
	public Expression visitPre_expr(Pre_exprContext ctx) {
		// TODO Skipping every production: "in" etc. and expr_attrs pre_expr
		if (ctx.post_expr() != null)
			return visitPost_expr(ctx.post_expr());

		boolean mutable = false;
		if (ctx.getChild(1) != null && ctx.getChild(1).getText().equals("mut"))
			mutable = true;

		switch (ctx.children.get(0).getText()) {
		case "-":
			return new RustMinusExpression(currentCfg, locationOf(ctx, filePath), visitPre_expr(ctx.pre_expr()));
		case "!":
			return new RustNotExpression(currentCfg, locationOf(ctx, filePath), visitPre_expr(ctx.pre_expr()));
		case "&":
			return new RustRefExpression(currentCfg, locationOf(ctx, filePath), visitPre_expr(ctx.pre_expr()), mutable);
		case "&&":
			return new RustDoubleRefExpression(currentCfg, locationOf(ctx, filePath), visitPre_expr(ctx.pre_expr()),
					mutable);
		case "*":
			return new RustDerefExpression(currentCfg, locationOf(ctx, filePath), visitPre_expr(ctx.pre_expr()));
		case "box":
			return new RustBoxExpression(currentCfg, locationOf(ctx, filePath), visitPre_expr(ctx.pre_expr()));
		default:
			return null;
		}
	}

	@Override
	public Expression visitCast_expr(Cast_exprContext ctx) {
		if (ctx.pre_expr() != null)
			return visitPre_expr(ctx.pre_expr());

		Expression left = visitCast_expr(ctx.cast_expr());
		Type type = new RustTypeVisitor(filePath, unit, program).visitTy_sum(ctx.ty_sum());

		return new RustCastExpression(currentCfg, locationOf(ctx, filePath), type, left);
	}

	@Override
	public Expression visitMul_expr(Mul_exprContext ctx) {
		if (ctx.mul_expr() == null)
			return visitCast_expr(ctx.cast_expr());

		Expression left = visitMul_expr(ctx.mul_expr());
		Expression right = visitCast_expr(ctx.cast_expr());
		String symbol = ctx.children.get(1).getText();
		if (symbol.equals("*"))
			return new RustMulExpression(currentCfg, locationOf(ctx, filePath), left, right);
		else if (symbol.equals("/"))
			return new RustDivExpression(currentCfg, locationOf(ctx, filePath), left, right);
		else
			return new RustModExpression(currentCfg, locationOf(ctx, filePath), left, right);
	}

	@Override
	public Expression visitAdd_expr(Add_exprContext ctx) {
		if (ctx.add_expr() == null)
			return visitMul_expr(ctx.mul_expr());

		Expression left = visitAdd_expr(ctx.add_expr());
		Expression right = visitMul_expr(ctx.mul_expr());
		String symbol = ctx.children.get(1).getText();
		if (symbol.equals("+"))
			return new RustAddExpression(currentCfg, locationOf(ctx, filePath), left, right);
		else
			return new RustSubExpression(currentCfg, locationOf(ctx, filePath), left, right);
	}

	@Override
	public Expression visitShift_expr(Shift_exprContext ctx) {
		if (ctx.shift_expr() == null)
			return visitAdd_expr(ctx.add_expr());

		Expression left = visitShift_expr(ctx.shift_expr());
		Expression right = visitAdd_expr(ctx.add_expr());
		String symbol = ctx.children.get(1).getText();
		if (symbol.equals("<"))
			return new RustLeftShiftExpression(currentCfg, locationOf(ctx, filePath), left, right);
		else
			return new RustRightShiftExpression(currentCfg, locationOf(ctx, filePath), left, right);
	}

	@Override
	public Expression visitBit_and_expr(Bit_and_exprContext ctx) {
		if (ctx.bit_and_expr() == null)
			return visitShift_expr(ctx.shift_expr());

		Expression left = visitBit_and_expr(ctx.bit_and_expr());
		Expression right = visitShift_expr(ctx.shift_expr());
		return new RustAndBitwiseExpression(currentCfg, locationOf(ctx, filePath), left, right);
	}

	@Override
	public Expression visitBit_xor_expr(Bit_xor_exprContext ctx) {
		if (ctx.bit_xor_expr() == null)
			return visitBit_and_expr(ctx.bit_and_expr());

		Expression left = visitBit_xor_expr(ctx.bit_xor_expr());
		Expression right = visitBit_and_expr(ctx.bit_and_expr());
		return new RustXorBitwiseExpression(currentCfg, locationOf(ctx, filePath), left, right);
	}

	@Override
	public Expression visitBit_or_expr(Bit_or_exprContext ctx) {
		if (ctx.bit_or_expr() == null)
			return visitBit_xor_expr(ctx.bit_xor_expr());

		Expression left = visitBit_or_expr(ctx.bit_or_expr());
		Expression right = visitBit_xor_expr(ctx.bit_xor_expr());
		return new RustOrBitwiseExpression(currentCfg, locationOf(ctx, filePath), left, right);
	}

	@Override
	public Expression visitCmp_expr(Cmp_exprContext ctx) {
		Expression left = visitBit_or_expr(ctx.bit_or_expr(0));

		if (ctx.getChildCount() > 1) {
			Expression right = visitBit_or_expr(ctx.bit_or_expr(1));

			switch (ctx.getChild(1).getText()) {
			case "==":
				return new RustEqualExpression(currentCfg, locationOf(ctx, filePath), left, right);
			case "!=":
				return new RustNotEqualExpression(currentCfg, locationOf(ctx, filePath), left, right);
			case "<":
				return new RustLessExpression(currentCfg, locationOf(ctx, filePath), left, right);
			case "<=":
				return new RustLessEqualExpression(currentCfg, locationOf(ctx, filePath), left, right);
			case ">":
				// Since the greater equal sign is split in the g4 grammar, a
				// check is necessary
				if (ctx.getChild(ctx.getChildCount() - 2).getText().equals("="))
					return new RustGreaterEqualExpression(currentCfg, locationOf(ctx, filePath), left, right);

				return new RustGreaterExpression(currentCfg, locationOf(ctx, filePath), left, right);
			}
		}

		return left;
	}

	@Override
	public Expression visitAnd_expr(And_exprContext ctx) {
		if (ctx.and_expr() == null)
			return visitCmp_expr(ctx.cmp_expr());

		Expression left = visitAnd_expr(ctx.and_expr());
		Expression right = visitCmp_expr(ctx.cmp_expr());
		return new RustAndExpression(currentCfg, locationOf(ctx, filePath), left, right);
	}

	@Override
	public Expression visitOr_expr(Or_exprContext ctx) {
		if (ctx.or_expr() == null)
			return visitAnd_expr(ctx.and_expr());

		Expression left = visitOr_expr(ctx.or_expr());
		Expression right = visitAnd_expr(ctx.and_expr());
		return new RustOrExpression(currentCfg, locationOf(ctx, filePath), left, right);
	}

	@Override
	public Expression visitRange_expr(Range_exprContext ctx) {
		if (ctx.children.size() == 1) { // First production
			return visitOr_expr(ctx.or_expr(0));
		} else if (ctx.children.size() == 3) { // Second full production
			Expression left = visitOr_expr(ctx.or_expr().get(0));
			Expression right = visitOr_expr(ctx.or_expr().get(1));

			return new RustRangeExpression(currentCfg, locationOf(ctx, filePath), left, right);

		} else { // Second (case with two members) and third production
			if (ctx.getChild(0).getText().equals("..")) { // Third production
				if (ctx.or_expr() != null) {
					// TODO The following here is to parse "..end" which is a
					// RangeTo type,
					// that does not have a Iterator implementation, but it is
					// used as slicing index.
					// https://doc.rust-lang.org/std/ops/struct.RangeTo.html
					// We should figure that out later
					return null;
				}

				// TODO The following here is to parse ".." which is a RangeFull
				// type,
				// that does not have a Iterator implementation, but it is used
				// as slicing index.
				// https://doc.rust-lang.org/std/ops/struct.RangeFull.html
				// We should figure that out later
				return null;

			} else { // Second (case with two members) production
				Expression left = visitOr_expr(ctx.or_expr().get(0));
				return new RustRangeFromExpression(currentCfg, locationOf(ctx, filePath), left);
			}
		}
	}

	@Override
	public Expression visitAssign_expr(Assign_exprContext ctx) {
		if (ctx.assign_expr() == null)
			return visitRange_expr(ctx.range_expr());

		Expression rangeExpr = visitRange_expr(ctx.range_expr());
		Expression right = visitAssign_expr(ctx.assign_expr());

		switch (ctx.getChild(1).getText()) {
		case "=":
			return new RustAssignment(currentCfg, locationOf(ctx, filePath), rangeExpr, rangeExpr.getStaticType(),
					right);
		case "*=":
			return new RustAssignment(currentCfg, locationOf(ctx, filePath), rangeExpr, rangeExpr.getStaticType(),
					new RustMulExpression(currentCfg, locationOf(ctx, filePath), rangeExpr, right));
		case "/=":
			return new RustAssignment(currentCfg, locationOf(ctx, filePath), rangeExpr, rangeExpr.getStaticType(),
					new RustDivExpression(currentCfg, locationOf(ctx, filePath), rangeExpr, right));
		case "%=":
			return new RustAssignment(currentCfg, locationOf(ctx, filePath), rangeExpr, rangeExpr.getStaticType(),
					new RustModExpression(currentCfg, locationOf(ctx, filePath), rangeExpr, right));
		case "+=":
			return new RustAssignment(currentCfg, locationOf(ctx, filePath), rangeExpr, rangeExpr.getStaticType(),
					new RustAddExpression(currentCfg, locationOf(ctx, filePath), rangeExpr, right));
		case "-=":
			return new RustAssignment(currentCfg, locationOf(ctx, filePath), rangeExpr, rangeExpr.getStaticType(),
					new RustSubExpression(currentCfg, locationOf(ctx, filePath), rangeExpr, right));
		case "<<=":
			return new RustAssignment(currentCfg, locationOf(ctx, filePath), rangeExpr, rangeExpr.getStaticType(),
					new RustLeftShiftExpression(currentCfg, locationOf(ctx, filePath), rangeExpr, right));
		case ">": // catches only ">" which is separated in the g4 grammar
			return new RustAssignment(currentCfg, locationOf(ctx, filePath), rangeExpr, rangeExpr.getStaticType(),
					new RustRightShiftExpression(currentCfg, locationOf(ctx, filePath), rangeExpr, right));
		case "&=":
			return new RustAssignment(currentCfg, locationOf(ctx, filePath), rangeExpr, rangeExpr.getStaticType(),
					new RustAndBitwiseExpression(currentCfg, locationOf(ctx, filePath), rangeExpr, right));
		case "^=":
			return new RustAssignment(currentCfg, locationOf(ctx, filePath), rangeExpr, rangeExpr.getStaticType(),
					new RustXorBitwiseExpression(currentCfg, locationOf(ctx, filePath), rangeExpr, right));
		default: // operator "|="
			return new RustAssignment(currentCfg, locationOf(ctx, filePath), rangeExpr, rangeExpr.getStaticType(),
					new RustOrBitwiseExpression(currentCfg, locationOf(ctx, filePath), rangeExpr, right));
		}
	}

	@Override
	public Expression visitPost_expr_no_struct(Post_expr_no_structContext ctx) {
		if (ctx.prim_expr_no_struct() != null)
			return visitPrim_expr_no_struct(ctx.prim_expr_no_struct());

		Expression head = visitPost_expr_no_struct(ctx.post_expr_no_struct());

		RustAccessResolverKeeper tail = visitPost_expr_tail(ctx.post_expr_tail());

		return postExprTailParser(ctx, head, tail);
	}

	@Override
	public Expression visitPre_expr_no_struct(Pre_expr_no_structContext ctx) {
		if (ctx.post_expr_no_struct() != null)
			return visitPost_expr_no_struct(ctx.post_expr_no_struct());

		Expression expr = visitPre_expr_no_struct(ctx.pre_expr_no_struct());

		if (ctx.expr_attrs() != null) {
			// TODO skipping expr_attrs pre_expr_no_struct production
		}

		boolean mutable = (ctx.getChild(1).getText().equals("mut") ? true : false);

		switch (ctx.getChild(0).getText()) {
		case "-":
			return new RustMinusExpression(currentCfg, locationOf(ctx, filePath), expr);
		case "!":
			return new RustNotExpression(currentCfg, locationOf(ctx, filePath), expr);
		case "&":
			return new RustRefExpression(currentCfg, locationOf(ctx, filePath), expr, mutable);
		case "&&":
			return new RustDoubleRefExpression(currentCfg, locationOf(ctx, filePath), expr, mutable);
		case "*":
			return new RustDerefExpression(currentCfg, locationOf(ctx, filePath), expr);
		case "box":
			return new RustBoxExpression(currentCfg, locationOf(ctx, filePath), expr);
		default:
			// Preceding cases are exhaustive
			throw new UnsupportedOperationException(
					"Something went wrong during parsing of RustCodeMemeberVisito::visitPre_expr_no_struct");
		}
	}

	@Override
	public Expression visitCast_expr_no_struct(Cast_expr_no_structContext ctx) {
		if (ctx.pre_expr_no_struct() != null)
			return visitPre_expr_no_struct(ctx.pre_expr_no_struct());

		Expression left = visitCast_expr_no_struct(ctx.cast_expr_no_struct());
		Type type = new RustTypeVisitor(filePath, unit, program).visitTy_sum(ctx.ty_sum());

		return new RustCastExpression(currentCfg, locationOf(ctx, filePath), type, left);
	}

	@Override
	public Expression visitMul_expr_no_struct(Mul_expr_no_structContext ctx) {
		if (ctx.mul_expr_no_struct() == null)
			return visitCast_expr_no_struct(ctx.cast_expr_no_struct());

		if (ctx.getChild(1).getText().equals("*")) {
			Expression left = visitMul_expr_no_struct(ctx.mul_expr_no_struct());
			Expression right = visitCast_expr_no_struct(ctx.cast_expr_no_struct());

			return new RustMulExpression(currentCfg, locationOf(ctx, filePath), left, right);
		} else if (ctx.getChild(1).getText().equals("/")) {
			Expression left = visitMul_expr_no_struct(ctx.mul_expr_no_struct());
			Expression right = visitCast_expr_no_struct(ctx.cast_expr_no_struct());

			return new RustDivExpression(currentCfg, locationOf(ctx, filePath), left, right);
		} else {
			Expression left = visitMul_expr_no_struct(ctx.mul_expr_no_struct());
			Expression right = visitCast_expr_no_struct(ctx.cast_expr_no_struct());

			return new RustModExpression(currentCfg, locationOf(ctx, filePath), left, right);
		}
	}

	@Override
	public Expression visitAdd_expr_no_struct(Add_expr_no_structContext ctx) {
		if (ctx.add_expr_no_struct() == null)
			return visitMul_expr_no_struct(ctx.mul_expr_no_struct());

		if (ctx.getChild(1).getText().equals("+")) {
			Expression left = visitAdd_expr_no_struct(ctx.add_expr_no_struct());
			Expression right = visitMul_expr_no_struct(ctx.mul_expr_no_struct());

			return new RustAddExpression(currentCfg, locationOf(ctx, filePath), left, right);
		} else {
			Expression left = visitAdd_expr_no_struct(ctx.add_expr_no_struct());
			Expression right = visitMul_expr_no_struct(ctx.mul_expr_no_struct());

			return new RustSubExpression(currentCfg, locationOf(ctx, filePath), left, right);
		}
	}

	@Override
	public Expression visitShift_expr_no_struct(Shift_expr_no_structContext ctx) {
		if (ctx.shift_expr_no_struct() == null)
			return visitAdd_expr_no_struct(ctx.add_expr_no_struct());

		if (ctx.getChild(1).getText().equals("<")) {
			Expression left = visitShift_expr_no_struct(ctx.shift_expr_no_struct());
			Expression right = visitAdd_expr_no_struct(ctx.add_expr_no_struct());

			return new RustLeftShiftExpression(currentCfg, locationOf(ctx, filePath), left, right);
		} else {
			Expression left = visitShift_expr_no_struct(ctx.shift_expr_no_struct());
			Expression right = visitAdd_expr_no_struct(ctx.add_expr_no_struct());

			return new RustRightShiftExpression(currentCfg, locationOf(ctx, filePath), left, right);
		}
	}

	@Override
	public Expression visitBit_and_expr_no_struct(Bit_and_expr_no_structContext ctx) {
		if (ctx.bit_and_expr_no_struct() == null)
			return visitShift_expr_no_struct(ctx.shift_expr_no_struct());

		Expression left = visitBit_and_expr_no_struct(ctx.bit_and_expr_no_struct());
		Expression right = visitShift_expr_no_struct(ctx.shift_expr_no_struct());

		return new RustAndBitwiseExpression(currentCfg, locationOf(ctx, filePath), left, right);
	}

	@Override
	public Expression visitBit_xor_expr_no_struct(Bit_xor_expr_no_structContext ctx) {
		if (ctx.bit_xor_expr_no_struct() == null)
			return visitBit_and_expr_no_struct(ctx.bit_and_expr_no_struct());

		Expression left = visitBit_xor_expr_no_struct(ctx.bit_xor_expr_no_struct());
		Expression right = visitBit_and_expr_no_struct(ctx.bit_and_expr_no_struct());

		return new RustXorBitwiseExpression(currentCfg, locationOf(ctx, filePath), left, right);
	}

	@Override
	public Expression visitBit_or_expr_no_struct(Bit_or_expr_no_structContext ctx) {
		if (ctx.bit_or_expr_no_struct() == null)
			return visitBit_xor_expr_no_struct(ctx.bit_xor_expr_no_struct());

		Expression left = visitBit_or_expr_no_struct(ctx.bit_or_expr_no_struct());
		Expression right = visitBit_xor_expr_no_struct(ctx.bit_xor_expr_no_struct());

		return new RustOrBitwiseExpression(currentCfg, locationOf(ctx, filePath), left, right);
	}

	@Override
	public Expression visitCmp_expr_no_struct(Cmp_expr_no_structContext ctx) {
		Expression left = visitBit_or_expr_no_struct(ctx.bit_or_expr_no_struct(0));

		if (ctx.getChildCount() > 1) {
			Expression right = visitBit_or_expr_no_struct(ctx.bit_or_expr_no_struct(1));

			switch (ctx.getChild(1).getText()) {
			case "==":
				return new RustEqualExpression(currentCfg, locationOf(ctx, filePath), left, right);
			case "!=":
				return new RustNotEqualExpression(currentCfg, locationOf(ctx, filePath), left, right);
			case "<":
				return new RustLessExpression(currentCfg, locationOf(ctx, filePath), left, right);
			case "<=":
				return new RustLessEqualExpression(currentCfg, locationOf(ctx, filePath), left, right);
			case ">":
				// Since the greater equal sign is split in the g4 grammar, a
				// check is necessary
				if (ctx.getChild(ctx.getChildCount() - 2).getText().equals("="))
					return new RustGreaterEqualExpression(currentCfg, locationOf(ctx, filePath), left, right);

				return new RustGreaterExpression(currentCfg, locationOf(ctx, filePath), left, right);
			}
		}

		return left;
	}

	@Override
	public Expression visitAnd_expr_no_struct(And_expr_no_structContext ctx) {
		if (ctx.and_expr_no_struct() != null) {
			Expression and = visitAnd_expr_no_struct(ctx.and_expr_no_struct());
			Expression cmp = visitCmp_expr_no_struct(ctx.cmp_expr_no_struct());

			return new RustAndExpression(currentCfg, locationOf(ctx, filePath), and, cmp);
		}

		return visitCmp_expr_no_struct(ctx.cmp_expr_no_struct());
	}

	@Override
	public Expression visitOr_expr_no_struct(Or_expr_no_structContext ctx) {
		if (ctx.or_expr_no_struct() != null) {
			Expression or = visitOr_expr_no_struct(ctx.or_expr_no_struct());
			Expression and = visitAnd_expr_no_struct(ctx.and_expr_no_struct());

			return new RustOrExpression(currentCfg, locationOf(ctx, filePath), or, and);
		}

		return visitAnd_expr_no_struct(ctx.and_expr_no_struct());
	}

	@Override
	public Expression visitRange_expr_no_struct(Range_expr_no_structContext ctx) {
		if (ctx.children.size() == 1) { // First production
			return visitOr_expr_no_struct(ctx.or_expr_no_struct(0));

		} else if (ctx.children.size() == 3) { // Second full production
			Expression left = visitOr_expr_no_struct(ctx.or_expr_no_struct().get(0));
			Expression right = visitOr_expr_no_struct(ctx.or_expr_no_struct().get(1));

			return new RustRangeExpression(currentCfg, locationOf(ctx, filePath), left, right);

		} else { // Second (case with two members) and third production

			if (ctx.getChild(0).getText().equals("..")) { // Third production
				if (ctx.or_expr_no_struct() != null) {
					// TODO The following here is to parse "..end" which is a
					// RangeTo type,
					// that does not have a Iterator implementation, but it is
					// used as slicing index.
					// https://doc.rust-lang.org/std/ops/struct.RangeTo.html
					// We should figure that out later
					return null;
				}

				// TODO The following here is to parse ".." which is a RangeFull
				// type,
				// that does not have a Iterator implementation, but it is used
				// as slicing index.
				// https://doc.rust-lang.org/std/ops/struct.RangeFull.html
				// We should figure that out later
				return null;

			} else { // Second (case with two members) production
				Expression left = visitOr_expr_no_struct(ctx.or_expr_no_struct().get(0));
				return new RustRangeFromExpression(currentCfg, locationOf(ctx, filePath), left);
			}
		}
	}

	@Override
	public Expression visitAssign_expr_no_struct(Assign_expr_no_structContext ctx) {
		Expression rangeExpr = visitRange_expr_no_struct(ctx.range_expr_no_struct());

		if (ctx.assign_expr_no_struct() != null) {
			Expression right = visitAssign_expr_no_struct(ctx.assign_expr_no_struct());

			switch (ctx.getChild(1).getText()) {
			case "=":
				return new RustAssignment(currentCfg, locationOf(ctx, filePath), rangeExpr, rangeExpr.getStaticType(),
						right);
			case "*=":
				return new RustAssignment(currentCfg, locationOf(ctx, filePath), rangeExpr, rangeExpr.getStaticType(),
						new RustMulExpression(currentCfg, locationOf(ctx, filePath), rangeExpr, right));
			case "/=":
				return new RustAssignment(currentCfg, locationOf(ctx, filePath), rangeExpr, rangeExpr.getStaticType(),
						new RustDivExpression(currentCfg, locationOf(ctx, filePath), rangeExpr, right));
			case "%=":
				return new RustAssignment(currentCfg, locationOf(ctx, filePath), rangeExpr, rangeExpr.getStaticType(),
						new RustModExpression(currentCfg, locationOf(ctx, filePath), rangeExpr, right));
			case "+=":
				return new RustAssignment(currentCfg, locationOf(ctx, filePath), rangeExpr, rangeExpr.getStaticType(),
						new RustAddExpression(currentCfg, locationOf(ctx, filePath), rangeExpr, right));
			case "-=":
				return new RustAssignment(currentCfg, locationOf(ctx, filePath), rangeExpr, rangeExpr.getStaticType(),
						new RustSubExpression(currentCfg, locationOf(ctx, filePath), rangeExpr, right));
			case "<<=":
				return new RustAssignment(currentCfg, locationOf(ctx, filePath), rangeExpr, rangeExpr.getStaticType(),
						new RustLeftShiftExpression(currentCfg, locationOf(ctx, filePath), rangeExpr, right));
			case ">":
				return new RustAssignment(currentCfg, locationOf(ctx, filePath), rangeExpr, rangeExpr.getStaticType(),
						new RustRightShiftExpression(currentCfg, locationOf(ctx, filePath), rangeExpr, right));
			case "&=":
				return new RustAssignment(currentCfg, locationOf(ctx, filePath), rangeExpr, rangeExpr.getStaticType(),
						new RustAndBitwiseExpression(currentCfg, locationOf(ctx, filePath), rangeExpr, right));
			case "^=":
				return new RustAssignment(currentCfg, locationOf(ctx, filePath), rangeExpr, rangeExpr.getStaticType(),
						new RustXorBitwiseExpression(currentCfg, locationOf(ctx, filePath), rangeExpr, right));
			case "|=":
				return new RustAssignment(currentCfg, locationOf(ctx, filePath), rangeExpr, rangeExpr.getStaticType(),
						new RustOrBitwiseExpression(currentCfg, locationOf(ctx, filePath), rangeExpr, right));
			}
		}

		return rangeExpr;
	}

	@Override
	public Expression visitIdent(IdentContext ctx) {
		// TODO: everything is mapped as a variable reference, included auto,
		// default, union
		return new RustVariableRef(currentCfg, locationOf(ctx, filePath), ctx.getText(), false);
	}

	@Override
	public Object visitAny_ident(Any_identContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

}
