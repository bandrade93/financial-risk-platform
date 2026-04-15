import time
import sys
import os
import json
import pika
import psycopg2

from prometheus_client import Counter, Histogram, start_http_server

from ml_model import FraudModel

fraud_model = FraudModel()

print("Modelo de Machine Learning carregado")
sys.stdout.flush()

transactions_processed = Counter(
    "transactions_processed_total",
    "Total processed transactions"
)

transactions_failed = Counter(
    "transactions_failed_total",
    "Total failed transactions"
)

transaction_processing_time = Histogram(
    "transaction_processing_seconds",
    "Time spent processing transactions"
)

transaction_retries = Counter(
    "transaction_retries_total",
    "Total transaction retries"
)

start_http_server(8000)

print("Python worker iniciado")
sys.stdout.flush()

while True:
    try:
        connection = pika.BlockingConnection(
            pika.ConnectionParameters(
                host=os.getenv("RABBITMQ_HOST"),
                port=int(os.getenv("RABBITMQ_PORT")),
                credentials=pika.PlainCredentials(
                    os.getenv("RABBITMQ_USERNAME"),
                    os.getenv("RABBITMQ_PASSWORD")
                )
            )
        )

        print("Conectado ao RabbitMQ")
        sys.stdout.flush()
        break
    
    except Exception as e:
        print("Aguardando RabbitMQ...")
        sys.stdout.flush()
        time.sleep(5)

channel = connection.channel()

#Declarar fila (mesma configuração do Java)
channel.queue_declare(
    queue='transaction.created',
    durable=True,
    arguments={
        "x-dead-letter-exchange": "transaction.retry.exchange",
        "x-dead-letter-routing-key": "transaction.retry"
    }
)

def get_db_connection():
    return psycopg2.connect(
        host=os.getenv("DB_HOST"),
        port=os.getenv("DB_PORT"),
        dbname=os.getenv("DB_NAME"),
        user=os.getenv("DB_USER"),
        password=os.getenv("DB_PASSWORD")
    )


print("Aguardando mensagens...")
sys.stdout.flush()

from psycopg2 import errors

def callback(ch, method, properties, body):
    with transaction_processing_time.time():

        conn = None
        try:
            transaction = json.loads(body)
            transaction_id = transaction.get("id")

            correlation_id = None
            retry_count = 0

            if properties and properties.headers:
                correlation_id = properties.headers.get("correlationId")

                x_death = properties.headers.get("x-death")

                if x_death:
                    retry_count = x_death[0].get("count", 0)

            if retry_count > 0:
                transaction_retries.inc()

            if retry_count >= 3:
                transactions_failed.inc()
                
                print(json.dumps({
                    "event": "transaction_failed",
                    "correlationId": correlation_id,
                    "transactionId": transaction_id
                }))

                ch.basic_ack(delivery_tag=method.delivery_tag)
                return

            amount = transaction.get("amount", 0)

            fraud_probability = fraud_model.predict(amount)

            score = int(fraud_probability * 100)

            if score <= 30:
                level = "LOW"
            elif score <= 70:
                level = "MEDIUM"
            else:
                level = "HIGH"

            conn = get_db_connection()
            cursor = conn.cursor()

            cursor.execute(
                """
                INSERT INTO risk_analysis (transaction_id, risk_score, risk_level)
                VALUES (%s, %s, %s)
                """,
                (transaction.get("id"), score, level)
            )

            conn.commit()
            cursor.close()
            conn.close()

            print(json.dumps({
                "event": "transaction_processed",
                "transactionId": transaction.get("id"),
                "riskScore": score,
                "riskLevel": level,
                "fraudProbability": fraud_probability
            }))

            result_event = {
                "transactionId": transaction.get("id"),
                "riskScore": score,
                "riskLevel": level
            }

            ch.basic_publish(
                exchange="transaction.exchange",
                routing_key="transaction.analyzed",
                body=json.dumps(result_event),
                properties=pika.BasicProperties(
                    content_type="application/json",
                    delivery_mode=2,
                    headers={
                        "correlationId": correlation_id
                    }
                )
            )

            print("Evento transaction.analyzed enviado")

            transactions_processed.inc()

            ch.basic_ack(delivery_tag=method.delivery_tag)

        except errors.UniqueViolation:
            print(f"Transação {transaction_id} já analisada. Ignorando (idempotência).")

            if conn:
                conn.rollback()
                conn.close()

            ch.basic_ack(delivery_tag=method.delivery_tag)

        except Exception as e:
            transactions_failed.inc()

            print("Erro inesperado:", e)

            if conn:
                conn.rollback()
                conn.close()

            ch.basic_nack(
                delivery_tag=method.delivery_tag,
                requeue=False
            )

    sys.stdout.flush()

channel.basic_qos(prefetch_count=1)

channel.basic_consume(
    queue='transaction.created',
    on_message_callback=callback
)

channel.start_consuming()