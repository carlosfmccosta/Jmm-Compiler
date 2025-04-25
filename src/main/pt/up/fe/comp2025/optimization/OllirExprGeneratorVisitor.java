package pt.up.fe.comp2025.optimization;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ast.PreorderJmmVisitor;
import pt.up.fe.comp2025.ast.TypeUtils;

import static pt.up.fe.comp2025.ast.Kind.*;

/**
 * Generates OLLIR code from JmmNodes that are expressions.
 */
public class OllirExprGeneratorVisitor extends PreorderJmmVisitor<Void, OllirExprResult> {

    private static final String SPACE = " ";
    private static final String ASSIGN = ":=";
    private final String END_STMT = ";\n";

    private final SymbolTable table;

    private final TypeUtils types;
    private final OptUtils ollirTypes;


    public OllirExprGeneratorVisitor(SymbolTable table) {
        this.table = table;
        this.types = new TypeUtils(table);
        this.ollirTypes = new OptUtils(types);
    }


    @Override
    protected void buildVisitor() {
        addVisit(VAR_REF_EXPR, this::visitVarRef);
        addVisit(BINARY_EXPR, this::visitBinExpr);
        addVisit(INTEGER_LITERAL, this::visitInteger);
        addVisit("BooleanLiteral", this::visitBooleanLiteral);
        addVisit("VarRefExpr", this::visitVarRefExpr);
        addVisit("Parentesis", this::visitParentesis);
        addVisit("Negation", this::visitNegation);
        addVisit("ArrayDeclaration", this::visitArrayDeclaration);

//        setDefaultVisit(this::defaultVisit);
    }

    private OllirExprResult visitBooleanLiteral(JmmNode node, Void unused) {
        String value;
        if (node.get("value").equals("true")) {
            value = "1.bool";
        } else {
            value = "0.bool";
        }
        return new OllirExprResult(value);
    }

    private OllirExprResult visitVarRefExpr(JmmNode node, Void unused) {
        Type tipo = types.getType(node, table);
        return new OllirExprResult(node.get("name") + ollirTypes.toOllirType(tipo));

    }

    private OllirExprResult visitParentesis(JmmNode node, Void unused){
        return visit(node.getChild(0));
    }

    private OllirExprResult visitNegation(JmmNode node, Void unused){
        StringBuilder computation = new StringBuilder();
        var child = visit(node.getChild(0));
        String tipo = ".bool";
        String code = ollirTypes.nextTemp() + tipo;

        computation.append(child.getComputation());
        computation.append(code).append(" :=");
        computation.append(tipo).append(" !").append(tipo).append(" ");
        computation.append(child.getCode()).append(END_STMT);

        return new OllirExprResult(code, computation);
    }

    //ver o nextemp
    private OllirExprResult visitArrayDeclaration(JmmNode node, Void unused){
        StringBuilder computation = new StringBuilder();
        var child = visit(node.getChild(0));

        String tipo = ".array.i32";
        String code = ollirTypes.nextTemp() + tipo;

        computation.append(child.getComputation());
        computation.append(code).append(" :=").append(tipo);
        computation.append(" new(array, ").append(child.getCode());
        computation.append(")").append(tipo).append(END_STMT);

        return new OllirExprResult(code, computation);
    }

    private OllirExprResult visitInteger(JmmNode node, Void unused) {
        var intType = TypeUtils.newIntType();
        String ollirIntType = ollirTypes.toOllirType(intType);
        String code = node.get("value") + ollirIntType;
        return new OllirExprResult(code);
    }


    private OllirExprResult visitBinExpr(JmmNode node, Void unused) {

        var lhs = visit(node.getChild(0));
        var rhs = visit(node.getChild(1));

        StringBuilder computation = new StringBuilder();

        // code to compute the children
        computation.append(lhs.getComputation());
        computation.append(rhs.getComputation());

        // code to compute self
        Type resType = types.getExprType(node);
        String resOllirType = ollirTypes.toOllirType(resType);
        String code = ollirTypes.nextTemp() + resOllirType;

        computation.append(code).append(SPACE)
                .append(ASSIGN).append(resOllirType).append(SPACE)
                .append(lhs.getCode()).append(SPACE);

        Type type = types.getExprType(node);
        computation.append(node.get("op")).append(ollirTypes.toOllirType(type)).append(SPACE)
                .append(rhs.getCode()).append(END_STMT);

        return new OllirExprResult(code, computation);
    }


    private OllirExprResult visitVarRef(JmmNode node, Void unused) {

        var id = node.get("name");
        Type type = types.getExprType(node);
        String ollirType = ollirTypes.toOllirType(type);

        String code = id + ollirType;

        return new OllirExprResult(code);
    }

    /**
     * Default visitor. Visits every child node and return an empty result.
     *
     * @param node
     * @param unused
     * @return
     */
    private OllirExprResult defaultVisit(JmmNode node, Void unused) {

        for (var child : node.getChildren()) {
            visit(child);
        }

        return OllirExprResult.EMPTY;
    }

}
