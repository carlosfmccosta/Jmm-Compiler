package pt.up.fe.comp2025.ast;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2025.symboltable.JmmSymbolTable;

/**
 * Utility methods regarding types.
 */
public class TypeUtils {


    private final JmmSymbolTable table;

    public TypeUtils(SymbolTable table) {
        this.table = (JmmSymbolTable) table;
    }

    public static Type newIntType() {
        return new Type("int", false);
    }

    public static Type convertType(JmmNode typeNode) {

        // TODO: When you support new types, this must be updated
        var name = typeNode.get("name");
        var isArray = name.endsWith("[]");
        if(isArray){
            name = name.substring(0, name.length() - 2);
        }
        return new Type(name, isArray);
    }


    /**
     * Gets the {@link Type} of an arbitrary expression.
     *
     * @param expr
     * @return
     */
    public static Type getExprType(JmmNode expr) {
        var name = expr.getChildren().get(0).get("name");

        boolean isArray = name != null && name.endsWith("[]");

        if (isArray) {
            name = name.substring(0, name.length() - 2);
        }

        switch (name) {
            case "int":
                return new Type("int", isArray);
            case "boolean":
                return new Type("boolean", isArray);
            case "string":
                return new Type("string", isArray);
            default:
                return new Type("void", isArray);
        }
    }
    public static Type getType(JmmNode expr, SymbolTable table){
        switch (expr.getKind()) {
            case "BinaryOp":
                return new Type("int", false);
            default:
                return getExprType(expr);

        }
    }
}
