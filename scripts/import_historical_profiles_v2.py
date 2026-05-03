import pandas as pd
import psycopg2
import sys
import os

# =============================================
# CONFIGURATION
# =============================================
CSV_STATS_PATH = r'C:\Users\Dell\Desktop\PFE_TransactionManager\output\statistiques_clients.csv'
CSV_RECS_PATH = r'C:\Users\Dell\Desktop\PFE_TransactionManager\output\recommandations_clients.csv'

DB_CONFIG = {
    'host': 'localhost',
    'port': 5433,
    'database': 'smart_finance_wallet',
    'user': 'wallet_user',
    'password': 'wallet_password'
}

def get_connection():
    try:
        conn = psycopg2.connect(**DB_CONFIG)
        print("Connexion PostgreSQL réussie")
        return conn
    except Exception as e:
        print(f"Erreur de connexion : {e}")
        sys.exit(1)

# =============================================
# IMPORTER LES PROFILS HISTORIQUES
# =============================================
def import_historical_profiles(cursor):
    print("Lecture du CSV des profils...")
    
    if not os.path.exists(CSV_STATS_PATH):
        print(f"Fichier non trouvé : {CSV_STATS_PATH}")
        return False
    
    # CRITIQUE : decimal=',' pour gérer les virgules comme séparateur décimal
    df = pd.read_csv(CSV_STATS_PATH, sep=';', decimal=',', encoding='utf-8-sig')
    print(f"{len(df)} clients chargés")
    
    # Nettoyage des données
    df['montant_total'] = pd.to_numeric(df['montant_total'], errors='coerce').fillna(0)
    df['nb_transactions'] = pd.to_numeric(df['nb_transactions'], errors='coerce').fillna(0).astype(int)
    df['montant_moyen'] = pd.to_numeric(df['montant_moyen'], errors='coerce').fillna(0)
    
    # Vider la table avant insertion
    cursor.execute("TRUNCATE TABLE historical_profiles;")
    print("Table historical_profiles vidée")
    
    count = 0
    for _, row in df.iterrows():
        cursor.execute("""
            INSERT INTO historical_profiles 
            (client_id, profil, montant_total, nb_transactions, montant_moyen, imported_at)
            VALUES (%s, %s, %s, %s, %s, NOW())
        """, (
            str(row['client_id']),
            row['profil'],
            float(row['montant_total']),
            int(row['nb_transactions']),
            float(row['montant_moyen'])
        ))
        count += 1
    
    print(f"{count} profils historiques importés")
    return True

# =============================================
# MAIN
# =============================================
def main():
    print("=" * 50)
    print("IMPORT DES DONNÉES HISTORIQUES (CORRIGÉ)")
    print("=" * 50)
    
    conn = get_connection()
    cursor = conn.cursor()
    
    success_profiles = import_historical_profiles(cursor)
    
    conn.commit()
    
    cursor.execute("SELECT COUNT(*) FROM historical_profiles")
    count_profiles = cursor.fetchone()[0]
    
    print(f"\nhistorical_profiles : {count_profiles} lignes")
    
    # Afficher un exemple pour vérifier les montants
    cursor.execute("SELECT client_id, profil, montant_total, nb_transactions, montant_moyen FROM historical_profiles LIMIT 3;")
    rows = cursor.fetchall()
    print("\nExemple des données importées :")
    for row in rows:
        print(f"  {row[0][:8]}... | {row[1]} | {row[2]} | {row[3]} tx | {row[4]} TND")
    
    cursor.close()
    conn.close()
    
    if count_profiles > 0:
        print("\nIMPORT TERMINÉ AVEC SUCCÈS")
    else:
        print("\nAucun profil importé.")

if __name__ == "__main__":
    main()