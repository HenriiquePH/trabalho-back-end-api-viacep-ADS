package com.meuprojeto;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.hibernate.Session;
import org.hibernate.Transaction;

import java.io.IOException;
import java.net.URL;
import java.util.Date;
import java.util.List;
import java.util.Scanner;

public class CadastroEnderecoAluno {

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.println("=== Cadastro de Aluno ===");
        System.out.print("Informe o CEP do endereço: ");
        String cep = scanner.nextLine().replaceAll("[^0-9]", ""); // remove caracteres que não são números

        Session session = HibernateUtil.getSessionFactory().openSession();
        Transaction tx = session.beginTransaction();

        try {
            // Verificar se o CEP já existe no db
            List<Endereco> enderecos = session.createQuery("FROM Endereco e WHERE e.cep = :cep", Endereco.class)
                    .setParameter("cep", cep)
                    .list();

            Endereco endereco;
            if (!enderecos.isEmpty()) {
                // CEP já existe
                endereco = enderecos.get(0);
                System.out.println("Endereço já cadastrado: " + endereco.getLogradouro() + ", " + endereco.getCidade());
            } else {
                // CEP não existe - consultar API ViaCep
                endereco = consultarViaCEP(cep);
                if (endereco != null) {
                    endereco.setDataCadastro(new Date());
                    session.persist(endereco);
                    System.out.println("Endereço cadastrado com sucesso!");
                } else {
                    System.out.println("CEP inválido ou não encontrado.");
                    tx.rollback();
                    return;
                }
            }

            System.out.println("Logradouro: " + endereco.getLogradouro());
            System.out.println("Bairro: " + endereco.getBairro());
            System.out.println("Cidade: " + endereco.getCidade());
            System.out.println("Estado: " + endereco.getEstado());
            System.out.println("CEP: " + endereco.getCep());

            //Cadastrar o aluno
            System.out.print("Informe o nome do aluno: ");
            String nome = scanner.nextLine();
            System.out.print("Informe o e-mail do aluno: ");
            String email = scanner.nextLine();

            Aluno aluno = new Aluno();
            aluno.setNome(nome);
            aluno.setEmail(email);
            aluno.setEndereco(endereco);

            session.persist(aluno);

            tx.commit();
            System.out.println("Aluno cadastrado com sucesso!");

        } catch (Exception e) {
            tx.rollback();
            e.printStackTrace();
        } finally {
            session.close();
            HibernateUtil.shutdown();
        }
    }

    //Consultar CEP na API Viacep
    private static Endereco consultarViaCEP(String cep) {
        String url = "https://viacep.com.br/ws/" + cep + "/json/";
        ObjectMapper mapper = new ObjectMapper();
        try {
            JsonNode node = mapper.readTree(new URL(url));
            if (node.has("erro")) {
                return null;
            }

            Endereco endereco = new Endereco();
            endereco.setCep(cep);
            endereco.setLogradouro(node.get("logradouro").asText(""));
            endereco.setBairro(node.get("bairro").asText(""));
            endereco.setCidade(node.get("localidade").asText(""));
            endereco.setEstado(node.get("uf").asText(""));

            return endereco;

        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }
}
