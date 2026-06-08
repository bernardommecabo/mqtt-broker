@echo off
echo ========================================
echo  Gerando certificados MQTT Broker
echo ========================================

REM ── BROKER (CA) ──────────────────────────────────────────────────────────────
REM Gera o par RSA do broker — ele é a Autoridade Certificadora
keytool -genkeypair -alias broker -keyalg RSA -keysize 2048 ^
  -keystore broker.jks -storepass broker123 -keypass broker123 ^
  -dname "CN=MQTTBroker, OU=IFSC, O=MQTTBroker, L=Lages, ST=SC, C=BR" ^
  -validity 365

REM Exporta o certificado público do broker — clientes precisam dele para verificar
keytool -exportcert -alias broker -keystore broker.jks ^
  -storepass broker123 -file broker.cer -rfc

echo [OK] broker.jks e broker.cer gerados

REM ── CLIENTE ──────────────────────────────────────────────────────────────────
REM Gera o par RSA do cliente
keytool -genkeypair -alias client -keyalg RSA -keysize 2048 ^
  -keystore client.jks -storepass client123 -keypass client123 ^
  -dname "CN=client, OU=IFSC, O=MQTTBroker, L=Lages, ST=SC, C=BR" ^
  -validity 365

REM Gera a CSR — este arquivo é enviado para o professor/CA assinar
keytool -certreq -alias client -keystore client.jks ^
  -storepass client123 -file client.csr

echo [OK] client.jks e client.csr gerados
echo [!!] Envie o client.csr para o professor assinar

REM ── ASSINATURA (CA assina o cliente) ─────────────────────────────────────────
REM Este bloco simula o professor assinando — na apresentacao use o .cer que ele devolver
keytool -gencert -alias broker -keystore broker.jks ^
  -storepass broker123 -infile client.csr -outfile client.cer ^
  -rfc -validity 365

echo [OK] client.cer gerado (assinado pelo broker/CA)

REM ── IMPORTA O .CER ASSINADO DE VOLTA NO KEYSTORE DO CLIENTE ──────────────────
REM Primeiro importa o certificado da CA (broker), depois o do cliente assinado
keytool -importcert -alias broker-ca -keystore client.jks ^
  -storepass client123 -file broker.cer -noprompt

keytool -importcert -alias client -keystore client.jks ^
  -storepass client123 -file client.cer -noprompt

echo [OK] client.cer importado no client.jks
echo ========================================
echo  Certificados prontos!
echo  Arquivos gerados:
echo    broker.jks  - keystore do broker (nao compartilhar)
echo    broker.cer  - certificado publico do broker
echo    client.jks  - keystore do cliente (nao compartilhar)
echo    client.csr  - Necessario Assinatura do AC
echo    client.cer  - certificado do cliente assinado
echo ========================================
pause