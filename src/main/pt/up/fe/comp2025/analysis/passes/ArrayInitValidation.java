package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;

import java.util.List;

public class ArrayInitValidation extends AnalysisVisitor {

    @Override
    public void buildVisitor() {
        addVisit("Function", this::checkArrayAssignment);
        addVisit("Assignment", this::checkAssignment);
    }

    private Void checkAssignment(JmmNode jmmNode, SymbolTable symbolTable) {
        var name = jmmNode.getAncestor(Kind.METHOD_DECL).get().get("name");
        var type = TypeUtils.getType(jmmNode.getChild(1),symbolTable);
        String varName = extractVarName(jmmNode.getChild(0));
        if (varName == null) return null;

        var id = TypeUtils.auxGetType(varName, name, symbolTable);

        if (!type.equals(id)) {
            var message = String.format("Invalid Assignment. Expected: %s, Reality: %s", type, id);
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    jmmNode.getLine(),
                    jmmNode.getColumn(),
                    message,
                    null)
            );
        }
        return null;
    }

    private Void checkArrayAssignment(JmmNode jmmNode, SymbolTable symbolTable) {
        for (var child : jmmNode.getChildren()) {
            if(!TypeUtils.getType(child, symbolTable).equals(new Type("int", false))) {
                var message = String.format("Invalid type %s in array", TypeUtils.getType(child, symbolTable));
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        jmmNode.getLine(),
                        jmmNode.getColumn(),
                        message,
                        null)
                );
            }
        }
        return null;
    }

    private String extractVarName(JmmNode node) {
        if (node.getKind().equals("VarRefExpr")) {
            return node.get("name");
        } else if (node.getKind().equals("ArrayAccess")) {
            return extractVarName(node.getChild(0));
        }
        return null;
    }


}
