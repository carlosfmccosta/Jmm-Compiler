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

public class ArrayInWhileValidation extends AnalysisVisitor {

    @Override
    public void buildVisitor() {
        addVisit("While", this::checkArrayInWhile);
    }

    private Void checkArrayInWhile(JmmNode jmmNode, SymbolTable symbolTable) {
        var type = TypeUtils.getType(jmmNode.getChild(0), symbolTable);

        if (!type.equals(new Type("boolean", false))) {
            var message = String.format("Invalid type in while, %s", type);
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
