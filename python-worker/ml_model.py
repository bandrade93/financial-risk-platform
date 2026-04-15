import numpy as np
from sklearn.ensemble import IsolationForest

class FraudModel:
    def __init__(self):
        self.model = IsolationForest(
            n_estimators=100,si
            contamination=0.02,
            random_state=42
        )

        self.train()

    def train(self):
        data = []

        for _ in range(1000):
            amount = np.random.normal(3000, 1000)
            hour = np.random.randint(6, 23)

            data.append([amount, hour])

        X = np.array(data)

        self.model.fit(X)

    def predict(self, amount):
        
        hour = np.random.randint(0, 23)

        features = np.array([[amount, hour]])

        prediction = self.model.predict(features)

        if prediction[0] == -1:
            return 0.9
        else:
            return 0.1