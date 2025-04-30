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

    public static Type auxGetType(String string, String function, SymbolTable table) {
        for (var field : table.getFields()){
            if (field.getName().equals(string)) {
                return field.getType();
            }
        }

        for (var local : table.getLocalVariables(function)){
            if (local.getName().equals(string)) {
                return local.getType();
            }
        }
        for (var param : table.getParameters(function)){
            if (param.getName().equals(string)) {
                return param.getType();
            }
        }

        return new Type("void", false);
    }
    public static Type getType(JmmNode expr, SymbolTable table){
        switch (expr.getKind()) {
            case "IntegerLiteral":
                return new Type("int", false);
            case "BooleanLiteral":
                return new Type("boolean", false);
            case "VarRefExpr":
                for (var field : table.getFields()){
                    if (field.getName().equals(expr.get("name"))) {
                        return field.getType();
                    }
                }

                var name = expr.getAncestor(Kind.METHOD_DECL).get().get("name");

                for (var local : table.getLocalVariables(name)){
                    if (local.getName().equals(expr.get("name"))) {
                        return local.getType();
                    }
                }
                for (var param : table.getParameters(name)){
                    if (param.getName().equals(expr.get("name"))) {
                        return param.getType();
                    }
                }

                return new Type("undefined", false);
            case "Negation":
                return new Type("boolean", false);
            case "ID":
                return new Type(expr.get("name"), false);
            case "Length":
                return new Type("int", false);
            case "BinaryOp":
                return new Type("int", false);
            case "ArrayDeclaration":
                return  new Type("int", true);
            case "ArrayAccess":
                return new Type("int", false);
            case "Function":
                return new Type("int", true);
            case "FunctionCall": {
                var retType = table.getReturnType(expr.get("name"));
                if (retType != null) return retType;
                return new Type("void", false); // fallback
            }
            case "Less":
                return new Type("boolean", false);
            case "And":
                return new Type("boolean", false);
            default:
                return getExprType(expr);

        }
    }
}
