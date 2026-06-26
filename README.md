# aws-class3-dynamodb-lab

API REST mínima em **Java 21 + Spring Boot 3 + AWS SDK for Java v2** para o lab de **Amazon DynamoDB** do treinamento AWS (trilha Java → AWS, SAA-C03 / DVA-C02).

Foco exclusivo em **DynamoDB + health check**: CRUD, `query`, `scan` e operações em **lote** sobre uma tabela — sem RDS/JPA, S3, SNS ou SQS.

## Stack

- Java 21
- Spring Boot 3.5 (`web` + `actuator`)
- AWS SDK for Java v2 (`software.amazon.awssdk:dynamodb`)
- Maven

## Autenticação — sem access key no código

O `DynamoDbClient` usa **`DefaultCredentialsProvider`**, que resolve credenciais pela cadeia padrão da AWS:

- **Local:** variáveis de ambiente ou `~/.aws/credentials`
- **Na EC2:** a **IAM Role da instância** (instance profile) via IMDS

Nenhuma access key no código/repositório. Região fixada em `us-east-2` (`DynamoConfig`).

## Configuração

O nome da tabela vem do `application.yml` (injetado no `DynamoService` com `@Value`), com override por variável de ambiente:

```yaml
aws:
  dynamodb:
    table: ${AWS_DYNAMODB_TABLE:academia-java-aws}
```

## Pré-requisito — criar a tabela

A tabela precisa existir **na mesma região do client** (`us-east-2`), com partition key `id` (String):

```bash
aws dynamodb create-table \
  --table-name academia-java-aws \
  --attribute-definitions AttributeName=id,AttributeType=S \
  --key-schema AttributeName=id,KeyType=HASH \
  --billing-mode PAY_PER_REQUEST \
  --region us-east-2
```

## Como rodar

```bash
mvn clean package -DskipTests
mvn spring-boot:run
# ou: java -jar target/class3-0.0.1-SNAPSHOT.jar
```

A aplicação sobe em `http://localhost:8080` (sem depender de banco relacional).

## Endpoints

| Método | Rota | Descrição |
|--------|------|-----------|
| `GET`    | `/health` | Health check (`{"status":"UP"}`) |
| `POST`   | `/dynamodb/save?id=&nome=` | Cria/sobrescreve um item |
| `GET`    | `/dynamodb/find/{id}` | Busca por chave (GetItem) |
| `PUT`    | `/dynamodb/update?id=&nome=` | Atualiza o atributo `nome` |
| `DELETE` | `/dynamodb/delete/{id}` | Remove o item |
| `GET`    | `/dynamodb/query/{id}` | Query por partition key |
| `GET`    | `/dynamodb/scan` | Lista todos os itens (Scan) |
| `POST`   | `/dynamodb/batch-get` | BatchGetItem — body `["1","2"]` |
| `POST`   | `/dynamodb/batch-write` | BatchWriteItem — body `[{"id":"1","nome":"x"}]` |

### Exemplos (`curl`)

```bash
curl http://localhost:8080/health

curl -X POST "http://localhost:8080/dynamodb/save?id=1&nome=Davi"
curl http://localhost:8080/dynamodb/find/1
curl -X PUT "http://localhost:8080/dynamodb/update?id=1&nome=Davi-Jose"
curl http://localhost:8080/dynamodb/query/1
curl http://localhost:8080/dynamodb/scan
curl -X DELETE http://localhost:8080/dynamodb/delete/1

curl -X POST http://localhost:8080/dynamodb/batch-write \
  -H "Content-Type: application/json" \
  -d '[{"id":"10","nome":"A"},{"id":"11","nome":"B"}]'
```

## Estrutura

```
com.aws.class3
├── Class3Application
├── health/controller/HealthController     # GET /health
└── dynamo
    ├── config/DynamoConfig                 # DynamoDbClient: us-east-2 + DefaultCredentialsProvider
    ├── controller/DynamoController         # endpoints /dynamodb/*
    ├── service/DynamoService               # operações DynamoDB (tabela via ${aws.dynamodb.table})
    └── exception/DynamoExceptionHandler    # 404 / erros do DynamoDB
```

## Tratamento de erros

`@RestControllerAdvice` mapeia:

- `ResourceNotFoundException` → **404** (tabela/recurso inexistente — ex.: região errada)
- `DynamoDbException` → repassa o status real da AWS (ex.: **400** ValidationException, **403** AccessDenied)

Respostas de erro não vazam stack trace (`server.error.include-stacktrace=never`).

## Notas

- **Tabela é region-scoped:** a região do client (`us-east-2`) deve bater com a da tabela, senão `ResourceNotFoundException`.
- `id` é a **partition key** (String); o modelo deste lab guarda `{ id, nome }`.
- Actuator expõe **apenas** `/health`.

---

Lab de estudo — pós-graduação Java Elite + treinamento AWS.
