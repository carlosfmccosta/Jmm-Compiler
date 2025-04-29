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

public class BoolTimesIntValidation extends AnalysisVisitor {

    @Override
    public void buildVisitor() {
        addVisit("BinaryOp", this::checkBoolTimesInt);
    }


    private Void checkBoolTimesInt(JmmNode jmmNode, SymbolTable symbolTable) {
        var firstType = TypeUtils.getType(jmmNode.getChild(0), symbolTable);
        var secondType = TypeUtils.getType(jmmNode.getChild(1), symbolTable);


        // ver se o teste do bool * bool faz sentido
        if (!(firstType.equals(secondType) && (firstType.equals(new Type("int", false)) && secondType.equals(new Type("int", false))))) {
            var message = String.format("Invalid Operation. Expected: int * int, Reality: %s * %s", firstType, secondType);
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
