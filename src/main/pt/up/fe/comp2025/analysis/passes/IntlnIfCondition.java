package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;

public class IntlnIfCondition extends AnalysisVisitor {

    @Override
    public void buildVisitor() {
        addVisit("Ifcondition", this::evalExpr);
    }

    private Void evalExpr(JmmNode jmmNode, SymbolTable table) {
        var condition = jmmNode.getChild(0);
        var tipo = TypeUtils.getType(condition, table).getName();
        if(!tipo.equals("boolean")){
            var message = String.format("Invalid type %s in condition fields", tipo);
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    jmmNode.getLine(),
                    jmmNode.getColumn(),
                    message,
                    null)
            );
        }
        return  null;
    }
}
