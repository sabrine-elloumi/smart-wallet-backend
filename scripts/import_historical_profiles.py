import pandas as pd
import psycopg2
import sys
import os

# =============================================
# CONFIGURATION - ADAPTER SI NÉCESSAIRE
# =============================================
CSV_STATS_PATH = 'C:/Users/Dell/Desktop/PFE_TransactionManager/output/statistiques_clients.csv'
CSV_RECS_PATH = 'C:/Users/Dell/Desktop/PFE_TransactionManager/output/recommandations_clients.csv'

DB_CONFIG = {
    'host': 'localhost',
    'port': 5433,
    'database': 'smart_finance_wallet',
    'user': 'wallet_user',
    'password': 'wallet_password'
}

# =============================================
# FONCTIONS UTILITAIRES
# =============================================
def get_connection():
    """Établit la connexion PostgreSQL"""
    try:
        conn = psycopg2.connect(**DB_CONFIG)
        print("Connexion PostgreSQL réussie")
        return conn
    except Exception as e:
        print(f"Erreur de connexion : {e}")
        sys.exit(1)

def clear_tables(cursor):
    """Vide les tables avant import (optionnel - commenté par défaut)"""
    # cursor.execute("TRUNCATE TABLE historical_profiles RESTART IDENTITY CASCADE;")
    # cursor.execute("TRUNCATE TABLE profile_recommendations RESTART IDENTITY CASCADE;")
    # cursor.execute("TRUNCATE TABLE profile_offers RESTART IDENTITY CASCADE;")
    # print("Tables vidées (décommenter pour activer)")
    pass

# =============================================
# 1. IMPORTER LES PROFILS HISTORIQUES
# =============================================
def import_historical_profiles(cursor):
    print("\n📂 Lecture du CSV des profils...")
    
    if not os.path.exists(CSV_STATS_PATH):
        print(f"Fichier non trouvé : {CSV_STATS_PATH}")
        return False
    
    df = pd.read_csv(CSV_STATS_PATH, sep=';')
    print(f"{len(df)} clients chargés")
    
    # Nettoyage
    df['montant_total'] = df['montant_total'].fillna(0)
    df['nb_transactions'] = df['nb_transactions'].fillna(0).astype(int)
    df['montant_moyen'] = df['montant_moyen'].fillna(0)
    
    count = 0
    for _, row in df.iterrows():
        try:
            cursor.execute("""
                INSERT INTO historical_profiles 
                (client_id, profil, montant_total, nb_transactions, montant_moyen, imported_at)
                VALUES (%s, %s, %s, %s, %s, NOW())
                ON CONFLICT (client_id) DO UPDATE SET
                    profil = EXCLUDED.profil,
                    montant_total = EXCLUDED.montant_total,
                    nb_transactions = EXCLUDED.nb_transactions,
                    montant_moyen = EXCLUDED.montant_moyen,
                    imported_at = NOW()
            """, (
                str(row['client_id']),
                row['profil'],
                float(row['montant_total']),
                int(row['nb_transactions']),
                float(row['montant_moyen'])
            ))
            count += 1
        except Exception as e:
            print(f"Erreur ligne {count+1} : {e}")
    
    print(f"{count} profils historiques importés")
    return True

# =============================================
# 2. IMPORTER LES RECOMMANDATIONS
# =============================================
def import_recommendations(cursor):
    print("\n📂 Lecture du CSV des recommandations...")
    
    if not os.path.exists(CSV_RECS_PATH):
        print(f"Fichier non trouvé : {CSV_RECS_PATH}")
        return False
    
    df = pd.read_csv(CSV_RECS_PATH, sep=';')
    print(f"{len(df)} recommandations chargées")
    
    # Garder un seul exemplaire par profil
    df_unique = df.drop_duplicates(subset=['profil'])
    
    count = 0
    for _, row in df_unique.iterrows():
        try:
            cursor.execute("""
                INSERT INTO profile_recommendations 
                (profil, recommendation_1, recommendation_2, recommendation_3, recommendation_alert)
                VALUES (%s, %s, %s, %s, %s)
                ON CONFLICT (profil) DO UPDATE SET
                    recommendation_1 = EXCLUDED.recommendation_1,
                    recommendation_2 = EXCLUDED.recommendation_2,
                    recommendation_3 = EXCLUDED.recommendation_3,
                    recommendation_alert = EXCLUDED.recommendation_alert
            """, (
                row['profil'],
                row['recommendation_1'],
                row['recommendation_2'],
                row['recommendation_3'],
                row['recommendation_alert']
            ))
            count += 1
        except Exception as e:
            print(f"Erreur pour profil {row['profil']} : {e}")
    
    print(f" {count} recommandations importées ({len(df_unique)} profils uniques)")
    return True

# =============================================
# 3. IMPORTER LES OFFRES PAR PROFIL
# =============================================
def import_offers(cursor):
    print("\nInsertion des offres par profil...")
    
    offers = [
        ('Premium', 5.0, 'Cashback 5% + Conseiller financier dédié'),
        ('Gros dépensier actif', 3.0, 'Cashback 3% + Rapport mensuel détaillé'),
        ('Client régulier', 1.5, 'Programme de parrainage 50 TND/ami'),
        ('Client occasionnel', 5.0, '50 TND offerts + Cashback 5% pendant 3 mois')
    ]
    
    count = 0
    for profil, rate, desc in offers:
        try:
            cursor.execute("""
                INSERT INTO profile_offers (profil, cashback_rate, offer_description)
                VALUES (%s, %s, %s)
                ON CONFLICT (profil) DO UPDATE SET
                    cashback_rate = EXCLUDED.cashback_rate,
                    offer_description = EXCLUDED.offer_description
            """, (profil, rate, desc))
            count += 1
        except Exception as e:
            print(f"Erreur pour profil {profil} : {e}")
    
    print(f"{count} offres importées")
    return True

# =============================================
# MAIN
# =============================================
def main():
    print("=" * 50)
    print("IMPORT DES DONNÉES HISTORIQUES")
    print("=" * 50)
    
    # Connexion
    conn = get_connection()
    cursor = conn.cursor()
    
    # Optionnel : vider les tables (décommentez si besoin)
    # clear_tables(cursor)
    
    # Imports
    success_profiles = import_historical_profiles(cursor)
    success_recs = import_recommendations(cursor)
    success_offers = import_offers(cursor)
    
    # Validation
    conn.commit()
    
    print("\n" + "=" * 50)
    print("RÉCAPITULATIF")
    print("=" * 50)
    print(f"Profils historiques : {'✅' if success_profiles else '❌'}")
    print(f"Recommandations    : {'✅' if success_recs else '❌'}")
    print(f"Offres             : {'✅' if success_offers else '❌'}")
    
    # Afficher les compteurs finaux
    cursor.execute("SELECT COUNT(*) FROM historical_profiles")
    count_profiles = cursor.fetchone()[0]
    cursor.execute("SELECT COUNT(*) FROM profile_recommendations")
    count_recs = cursor.fetchone()[0]
    cursor.execute("SELECT COUNT(*) FROM profile_offers")
    count_offers = cursor.fetchone()[0]
    
    print(f"\nBilan final :")
    print(f"   - historical_profiles : {count_profiles} lignes")
    print(f"   - profile_recommendations : {count_recs} lignes")
    print(f"   - profile_offers : {count_offers} lignes")
    
    cursor.close()
    conn.close()
    
    print("\nIMPORT TERMINÉ AVEC SUCCÈS !")

if __name__ == "__main__":
    main()