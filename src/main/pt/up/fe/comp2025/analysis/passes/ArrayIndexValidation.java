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

public class ArrayIndexValidation extends AnalysisVisitor {

    @Override
    public void buildVisitor() {
        addVisit("ArrayAccess", this::checkArrayIndex);
    }

    private Void checkArrayIndex(JmmNode jmmNode, SymbolTable symbolTable) {
        var arrayType = TypeUtils.getType(jmmNode.getChild(0), symbolTable);
        var type = TypeUtils.getType(jmmNode.getChild(1), symbolTable);

        if (!(arrayType.equals(new Type("int", true)) && type.equals(new Type("int", false)))) {
            var message = String.format("Invalid Array Access. Expected: [int] - int, Reality: %s - %s", arrayType, type);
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


}
