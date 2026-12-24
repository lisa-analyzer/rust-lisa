package it.unipr.libraries;

import it.unipr.cfg.type.composite.RustRangeType;
import it.unipr.cfg.type.primitive.RustBooleanType;
import it.unipr.frontend.RustFrontendUtilities;
import it.unipr.frontend.visitor.RustTypeVisitor;
import it.unipr.libraries.loader.ClassDef;
import it.unipr.libraries.loader.Field;
import it.unipr.libraries.loader.LiSAType;
import it.unipr.libraries.loader.Library;
import it.unipr.libraries.loader.Method;
import it.unipr.libraries.loader.Parameter;
import it.unipr.libraries.loader.Runtime;
import it.unipr.libraries.loader.Type;
import it.unipr.rust.antlr.LibraryDefinitionParser.ClassDefContext;
import it.unipr.rust.antlr.LibraryDefinitionParser.FieldContext;
import it.unipr.rust.antlr.LibraryDefinitionParser.FileContext;
import it.unipr.rust.antlr.LibraryDefinitionParser.LibraryContext;
import it.unipr.rust.antlr.LibraryDefinitionParser.LisatypeContext;
import it.unipr.rust.antlr.LibraryDefinitionParser.MethodContext;
import it.unipr.rust.antlr.LibraryDefinitionParser.ParamContext;
import it.unipr.rust.antlr.LibraryDefinitionParser.TypeContext;
import it.unipr.rust.antlr.LibraryDefinitionParser.ValueContext;
import it.unipr.rust.antlr.LibraryDefinitionParserBaseVisitor;
import it.unive.lisa.program.SourceCodeLocation;
import it.unive.lisa.program.cfg.CodeLocation;
import it.unive.lisa.type.NumericType;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import org.antlr.v4.runtime.ParserRuleContext;
import org.apache.commons.lang3.tuple.Pair;

/**
 * Builds the libraries and the classes of a library specification from its
 * parse tree. The parts of the language of the specifications that Rust has no
 * counterpart for are rejected: classes are the ones of primitive types (e.g.,
 * {@code i32}) and of ranges (e.g., {@code Range}, see
 * {@link it.unipr.cfg.type.composite.RustRangeType}), with no hierarchy, and
 * parameters have no default values and are neither variadic nor keyword ones.
 * Functions and constants are in libraries, named after the path of their
 * module with dots (e.g., {@code std.cmp} for {@code std::cmp}), or in classes
 * (e.g., {@code MAX} of {@code i32}). The value of a constant (e.g.,
 * {@code field MAX type ...RustI32Type::INSTANCE default 2147483647}) is an
 * integer of its integer type, checked against the range of the type, or a
 * boolean of {@code bool}.
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 */
public class LibrarySpecificationParser extends LibraryDefinitionParserBaseVisitor<Object> {

	private final String file;

	/**
	 * Builds the parser.
	 *
	 * @param file the path of the specification
	 */
	public LibrarySpecificationParser(String file) {
		this.file = file;
	}

	private CodeLocation locationOf(ParserRuleContext ctx) {
		return new SourceCodeLocation(file, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
	}

	private LibraryParsingException unsupported(ParserRuleContext ctx, String what) {
		return new LibraryParsingException(file, what + " at " + locationOf(ctx) + ": " + ctx.getText());
	}

	@Override
	public ClassDef visitClassDef(ClassDefContext ctx) {
		if (ctx.ROOT() != null || ctx.SEALED() != null || ctx.base != null || ctx.type_name != null)
			throw unsupported(ctx,
					"Classes are the ones of primitive types and of ranges, with no root, sealing, base or type");
		if (RustTypeVisitor.primitiveType(ctx.name.getText()) == null && Arrays.stream(RustRangeType.Kind.values())
				.noneMatch(kind -> kind.getName().equals(ctx.name.getText())))
			throw unsupported(ctx,
					"Classes are supported only for primitive types (e.g., i32) and ranges (e.g., Range)");

		ClassDef cls = new ClassDef(locationOf(ctx), ctx.name.getText());
		for (MethodContext method : ctx.method())
			cls.getMethods().add(visitMethod(method));
		for (FieldContext field : ctx.field())
			cls.getFields().add(visitField(field));
		return cls;
	}

	@Override
	public Field visitField(FieldContext ctx) {
		Type type = visitType(ctx.type());
		if (ctx.DEFAULT() == null)
			return new Field(locationOf(ctx), ctx.INSTANCE() != null, ctx.name.getText(), type, null);
		if (ctx.INSTANCE() != null)
			throw unsupported(ctx, "Only constants (fields that are not instance ones) have a value");
		return new Field(locationOf(ctx), false, ctx.name.getText(), type, constantValue(ctx, type));
	}

	/**
	 * Yields the value of the given constant: an integer of its integer type
	 * (e.g., {@code default -128} for {@code i8}), or a boolean of
	 * {@code bool}.
	 */
	private Object constantValue(FieldContext ctx, Type type) {
		it.unive.lisa.type.Type lisaType = type.toLiSAType();
		ValueContext value = ctx.val;
		if (value.NUMBER() != null && lisaType.isNumericType() && lisaType.asNumericType().isIntegral()) {
			Number number = RustFrontendUtilities.integerValue(value.NUMBER().getText());
			BigInteger n = new BigInteger(number.toString());
			NumericType numeric = lisaType.asNumericType();
			int bits = numeric.getNBits();
			BigInteger min = numeric.isUnsigned() ? BigInteger.ZERO : BigInteger.ONE.shiftLeft(bits - 1).negate();
			BigInteger max = numeric.isUnsigned() ? BigInteger.ONE.shiftLeft(bits).subtract(BigInteger.ONE)
					: BigInteger.ONE.shiftLeft(bits - 1).subtract(BigInteger.ONE);
			if (n.compareTo(min) < 0 || n.compareTo(max) > 0)
				throw unsupported(ctx, "The value is not one of type " + lisaType);
			return number;
		}
		if (value.BOOLEAN() != null && lisaType instanceof RustBooleanType)
			return Boolean.parseBoolean(value.BOOLEAN().getText());
		throw unsupported(ctx, "Constants have integer values of integer types, or boolean ones of bool");
	}

	@Override
	public Parameter visitParam(ParamContext ctx) {
		if (ctx.STAR() != null || ctx.POWER() != null || ctx.AMP() != null || ctx.DEFAULT() != null)
			throw unsupported(ctx, "Rust parameters are neither variadic nor keyword ones, and have no default");
		return new Parameter(locationOf(ctx), ctx.name.getText(), visitType(ctx.type()));
	}

	@Override
	public Type visitType(TypeContext ctx) {
		if (ctx.libtype() != null)
			throw unsupported(ctx, "Library types are not supported yet");
		return visitLisatype(ctx.lisatype());
	}

	@Override
	public Type visitLisatype(LisatypeContext ctx) {
		return new LiSAType(ctx.type_name.getText(), ctx.type_field.getText());
	}

	@Override
	public Method visitMethod(MethodContext ctx) {
		Method method = new Method(locationOf(ctx), ctx.INSTANCE() != null, ctx.SEALED() != null,
				ctx.name.getText(), ctx.implementation.getText(), visitType(ctx.type()));
		for (ParamContext param : ctx.param())
			method.getParams().add(visitParam(param));
		return method;
	}

	@Override
	public Library visitLibrary(LibraryContext ctx) {
		if (!ctx.classDef().isEmpty())
			throw unsupported(ctx.classDef(0), "Classes of libraries are not supported yet");

		Library library = new Library(locationOf(ctx), ctx.name.getText().replace(".", "::"), ctx.loc.getText());
		for (MethodContext method : ctx.method())
			library.getMethods().add(visitMethod(method));
		for (FieldContext field : ctx.field())
			library.getFields().add(visitField(field));
		return library;
	}

	@Override
	public Pair<Runtime, Collection<Library>> visitFile(FileContext ctx) {
		if (!ctx.method().isEmpty())
			throw unsupported(ctx.method(0), "Functions are supported only in libraries");
		if (!ctx.field().isEmpty())
			throw unsupported(ctx.field(0), "Constants are supported only in libraries");

		Runtime runtime = new Runtime();
		for (ClassDefContext cls : ctx.classDef())
			runtime.getClasses().add(visitClassDef(cls));
		List<Library> libraries = new ArrayList<>();
		for (LibraryContext library : ctx.library())
			libraries.add(visitLibrary(library));
		return Pair.of(runtime, libraries);
	}

	/**
	 * An exception raised when a library specification cannot be read.
	 *
	 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
	 */
	public static class LibraryParsingException extends RuntimeException {

		private static final long serialVersionUID = 1L;

		/**
		 * Builds the exception.
		 *
		 * @param file   the path of the specification
		 * @param reason the reason
		 */
		public LibraryParsingException(String file, String reason) {
			super("Error while parsing library definitions from " + file + ": " + reason);
		}

		/**
		 * Builds the exception.
		 *
		 * @param file  the path of the specification
		 * @param cause the cause
		 */
		public LibraryParsingException(String file, Throwable cause) {
			super("Error while parsing library definitions from " + file, cause);
		}
	}

	/**
	 * An exception raised when a part of a library cannot be created (e.g., the
	 * class of the construct implementing a method is not found).
	 *
	 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
	 */
	public static class LibraryCreationException extends RuntimeException {

		private static final long serialVersionUID = 1L;

		/**
		 * Builds the exception.
		 *
		 * @param reason the reason
		 */
		public LibraryCreationException(String reason) {
			super(reason);
		}

		/**
		 * Builds the exception.
		 *
		 * @param cause the cause
		 */
		public LibraryCreationException(Throwable cause) {
			super("Creating part of a library", cause);
		}
	}
}
