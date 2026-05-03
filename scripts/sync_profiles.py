import pandas as pd
import psycopg2
import sys

# =============================================
# 1. Lire le CSV généré par l'ETL
# =============================================
csv_path = 'C:/Users/Dell/Desktop/PFE_TransactionManager/output/statistiques_clients.csv'

try:
    df_stats = pd.read_csv(csv_path, sep=';')
    print(f"CSV chargé : {len(df_stats)} clients")
except FileNotFoundError:
    print(f"Fichier non trouvé : {csv_path}")
    sys.exit(1)

# =============================================
# 2. Connexion à PostgreSQL 
# =============================================
try:
    conn = psycopg2.connect(
        host="localhost",
        port=5433,
        database="smart_finance_wallet",  
        user="wallet_user",               
        password="wallet_password"        
    )
    cursor = conn.cursor()
    print("Connexion PostgreSQL réussie")
except Exception as e:
    print(f"Erreur de connexion : {e}")
    sys.exit(1)

# =============================================
# 3. Vérifier que la colonne profile_type existe
# =============================================
try:
    cursor.execute("""
        SELECT column_name 
        FROM information_schema.columns 
        WHERE table_name='users' AND column_name='profile_type'
    """)
    if not cursor.fetchone():
        print("La colonne 'profile_type' n'existe pas. Création...")
        cursor.execute("ALTER TABLE users ADD COLUMN profile_type VARCHAR(50)")
        cursor.execute("ALTER TABLE users ADD COLUMN profile_updated_at TIMESTAMP")
        conn.commit()
        print("Colonnes ajoutées avec succès")
except Exception as e:
    print(f"Erreur lors de la vérification/création des colonnes : {e}")

# =============================================
# 4. Mettre à jour les profils
# =============================================
updated = 0
for _, row in df_stats.iterrows():
    client_id = row['client_id']
    profil = row['profil']
    
    try:
        cursor.execute(
            "UPDATE users SET profile_type = %s, profile_updated_at = NOW() WHERE id::text = %s",
            (profil, client_id)
        )
        updated += cursor.rowcount
    except Exception as e:
        print(f"Erreur pour client {client_id} : {e}")

conn.commit()
print(f"{updated} profils mis à jour sur {len(df_stats)} clients lus")

cursor.close()
conn.close()
print("Script terminé avec succès !")