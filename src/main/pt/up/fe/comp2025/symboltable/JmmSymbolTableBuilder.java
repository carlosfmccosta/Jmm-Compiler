package pt.up.fe.comp2025.symboltable;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;
import pt.up.fe.specs.util.SpecsCheck;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static pt.up.fe.comp2025.ast.Kind.*;

public class JmmSymbolTableBuilder {

    // In case we want to already check for some semantic errors during symbol table building.
    private List<Report> reports;

    public List<Report> getReports() {
        return reports;
    }

    private static Report newError(JmmNode node, String message) {
        return Report.newError(
                Stage.SEMANTIC,
                node.getLine(),
                node.getColumn(),
                message,
                null);
    }

    public JmmSymbolTable build(JmmNode root) {

        reports = new ArrayList<>();

        System.out.println(root.toTree());


        // TODO: After your grammar supports more things inside the program (e.g., imports) you will have to change this
        JmmNode classDecl = root.getChild(root.getNumChildren() - 1);

        SpecsCheck.checkArgument(classDecl != null, () -> "Expected a class declaration, but none was found.");

        String className = buildClassName(root);
        var imports = buildImports(root);
        var methods = buildMethods(classDecl);
        var fields = buildFields(classDecl);
        var superClassName = buildSuperClassName(root);
        var returnTypes = buildReturnTypes(classDecl);
        var params = buildParams(classDecl);
        var locals = buildLocals(classDecl);

        return new JmmSymbolTable(className, methods, returnTypes, params, locals, fields, superClassName, imports);
    }

    private String buildClassName(JmmNode root) {
        return root.getChild(root.getNumChildren() - 1).get("name");
    }

    private String buildSuperClassName(JmmNode root) {
        if(root.getChild(root.getNumChildren() - 1).hasAttribute("superName")){
            return root.getChild(root.getNumChildren() - 1).get("superName");
        }
        return null;
    }


    private Map<String, Type> buildReturnTypes(JmmNode classDecl) {
        Map<String, Type> map = new HashMap<>();

        for (var method : classDecl.getChildren(METHOD_DECL)) {
            var node = method.getChildren().get(0);
            Type returnType;
            // TODO: After you add more types besides 'int', you will have to update this
            returnType = TypeUtils.convertType(node);
            map.put(method.get("name"), returnType);
        }

        return map;
    }


    private Map<String, List<Symbol>> buildParams(JmmNode classDecl) {
        Map<String, List<Symbol>> map = new HashMap<>();

        for (var method : classDecl.getChildren(METHOD_DECL)) {
            String methodName = method.get("name");
            List<Symbol> parameters = new ArrayList<>();

            for (var param : method.getChildren(PARAM)) {
                JmmNode typeNode = param.getChild(0);
                Type paramType = TypeUtils.convertType(typeNode);
                String paramName = param.get("name");
                Symbol paramSymbol = new Symbol(paramType, paramName);
                parameters.add(paramSymbol);
            }

            map.put(methodName, parameters);
        }

        return map;
    }

    private List<String> buildImports(JmmNode root) {
        List<String> imports = new ArrayList<>();

        for (var importDecl : root.getChildren(Kind.IMPORT_DECL)) {
            StringBuilder importPath = new StringBuilder();

            for (var part : importDecl.getChildren(ID)) {
                importPath.append(".").append(part.get("name"));
            }

            imports.add(importPath.toString());
        }

        return imports;
    }

    private List<Symbol> buildFields(JmmNode classDecl) {
        List<Symbol> fields = new ArrayList<>();

        for (var varDecl : classDecl.getChildren(Kind.VAR_DECL)) {
            JmmNode typeNode = varDecl.getChild(0); // O primeiro filho é o tipo
            Type fieldType = TypeUtils.convertType(typeNode); // Converte o tipo
            String fieldName = varDecl.get("name"); // Obtém o nome do campo
            Symbol fieldSymbol = new Symbol(fieldType, fieldName);

            System.out.println("Campo encontrado: " + fieldSymbol); // Debug
            fields.add(fieldSymbol);
        }

        return fields;
    }



    private Map<String, List<Symbol>> buildLocals(JmmNode classDecl) {

        var map = new HashMap<String, List<Symbol>>();

        for (var method : classDecl.getChildren(METHOD_DECL)) {
            var name = method.get("name");
            var locals = method.getChildren(VAR_DECL).stream()
                    // TODO: When you support new types, this code has to be updated
                    .map(varDecl -> new Symbol(TypeUtils.getExprType(varDecl), varDecl.get("name")))
                    .toList();


            map.put(name, locals);
        }

        return map;
    }

    private List<String> buildMethods(JmmNode classDecl) {

        var methods = classDecl.getChildren(METHOD_DECL).stream()
                .map(method -> method.get("name"))
                .toList();

        return methods;
    }


}
